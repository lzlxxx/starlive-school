package com.starlive.org.util;

import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import lombok.extern.slf4j.Slf4j;
import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.Frame;
import org.bytedeco.javacv.Java2DFrameConverter;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;

@Component
@Slf4j
public class VideoThumbnailUtil {

    /**
     * 从 MinIO 视频生成封面并上传
     * @param minioClient MinIO 客户端
     * @param videoBucket 视频所在桶
     * @param videoObject 视频对象名
     * @param coverBucket 封面桶
     * @param coverObject 封面对象名
     * @return 封面 URL
     */
    public String generateAndUploadThumbnail(MinioClient minioClient, 
                                              String videoBucket, 
                                              String videoObject,
                                              String coverBucket, 
                                              String coverObject,
                                              String endpoint) {
        FFmpegFrameGrabber grabber = null;
        try {
            // 1. 从 MinIO 获取视频流
            InputStream videoStream = minioClient.getObject(
                io.minio.GetObjectArgs.builder()
                    .bucket(videoBucket)
                    .object(videoObject)
                    .build()
            );

            // 2. 使用 FFmpeg 抓取第一帧
            grabber = new FFmpegFrameGrabber(videoStream);
            grabber.start();

            // 跳到第 1 秒（避免黑屏）
            grabber.setTimestamp(1000000); // 微秒
            Frame frame = grabber.grabImage();

            if (frame == null) {
                // 如果第 1 秒没有帧，取第一帧
                grabber.setTimestamp(0);
                frame = grabber.grabImage();
            }

            // 3. 转换为 BufferedImage
            Java2DFrameConverter converter = new Java2DFrameConverter();
            BufferedImage bufferedImage = converter.convert(frame);

            // 4. 转换为 JPG 字节流
            ByteArrayOutputStream os = new ByteArrayOutputStream();
            ImageIO.write(bufferedImage, "jpg", os);
            byte[] imageBytes = os.toByteArray();

            // 5. 上传到 MinIO
            ByteArrayInputStream inputStream = new ByteArrayInputStream(imageBytes);
            minioClient.putObject(
                PutObjectArgs.builder()
                    .bucket(coverBucket)
                    .object(coverObject)
                    .stream(inputStream, imageBytes.length, -1)
                    .contentType("image/jpeg")
                    .build()
            );

            // 6. 返回封面 URL
            String coverUrl = String.format("%s/%s/%s", endpoint, coverBucket, coverObject);
            log.info("视频封面生成成功: {}", coverUrl);
            return coverUrl;

        } catch (Exception e) {
            log.error("生成视频封面失败", e);
            return null;
        } finally {
            if (grabber != null) {
                try {
                    grabber.stop();
                    grabber.release();
                } catch (Exception e) {
                    log.error("释放资源失败", e);
                }
            }
        }
    }
}

