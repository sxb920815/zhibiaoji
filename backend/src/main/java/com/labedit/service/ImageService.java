package com.labedit.service;

import com.labedit.common.exception.BusinessException;
import com.labedit.config.MinIOConfig;
import com.labedit.entity.Image;
import com.labedit.repository.ImageRepository;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.PutObjectArgs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@Service
public class ImageService {

    private static final Logger log = LoggerFactory.getLogger(ImageService.class);

    private final MinIOConfig minIOConfig;
    private final ImageRepository imageRepository;
    private final AIService aiService;

    public ImageService(MinIOConfig minIOConfig,
                        ImageRepository imageRepository, AIService aiService) {
        this.minIOConfig = minIOConfig;
        this.imageRepository = imageRepository;
        this.aiService = aiService;
    }

    /**
     * 上传图片并进行AI分析。
     *
     * @param userId    用户ID
     * @param file      图片文件
     * @param tagNames  标签名列表（逗号分隔），用于AI提示
     * @return 包含URL和AI分析结果的Image实体
     */
    public Image uploadAndAnalyze(Long userId, MultipartFile file, String tagNames) {
        try {
            var client = minIOConfig.getClient();
            String bucket = minIOConfig.getBucket();

            if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
                client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            }

            String originalName = file.getOriginalFilename();
            String ext = "";
            if (originalName != null && originalName.contains(".")) {
                ext = originalName.substring(originalName.lastIndexOf("."));
            }
            String objectName = userId + "/" + UUID.randomUUID() + ext;

            client.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectName)
                    .stream(file.getInputStream(), file.getSize(), -1)
                    .contentType(file.getContentType())
                    .build());

            String url = minIOConfig.getEndpoint() + "/" + bucket + "/" + objectName;

            String aiResult = aiService.analyzeAndMapTags(file.getBytes(), tagNames);

            Image image = new Image();
            image.setUserId(userId);
            image.setUrl(url);
            image.setAiAnalysisResult(aiResult);
            image = imageRepository.save(image);

            log.info("图片上传成功: {}, AI分析完成", url);
            return image;

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("图片上传失败", e);
            throw new BusinessException("图片上传失败: " + e.getMessage());
        }
    }

    /**
     * 上传图片但不进行AI分析（仅上传）。
     */
    public Image uploadOnly(Long userId, MultipartFile file) {
        try {
            var client = minIOConfig.getClient();
            String bucket = minIOConfig.getBucket();

            if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
                client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            }

            String originalName = file.getOriginalFilename();
            String ext = "";
            if (originalName != null && originalName.contains(".")) {
                ext = originalName.substring(originalName.lastIndexOf("."));
            }
            String objectName = userId + "/" + UUID.randomUUID() + ext;

            client.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectName)
                    .stream(file.getInputStream(), file.getSize(), -1)
                    .contentType(file.getContentType())
                    .build());

            String url = minIOConfig.getEndpoint() + "/" + bucket + "/" + objectName;

            Image image = new Image();
            image.setUserId(userId);
            image.setUrl(url);
            return imageRepository.save(image);

        } catch (Exception e) {
            log.error("图片上传失败", e);
            throw new BusinessException("图片上传失败");
        }
    }
}
