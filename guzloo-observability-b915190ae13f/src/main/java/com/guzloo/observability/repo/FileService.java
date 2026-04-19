package com.guzloo.observability.repo;

import com.amazonaws.HttpMethod;
import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.model.*;
import com.amazonaws.util.IOUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.net.URL;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@Slf4j
public class FileService {


    @Autowired
    private AmazonS3 s3Client;


    public String bucketName = "uploadimageapp";



    public List<String> getAllfile() {
        ListObjectsV2Request listObjectRequest = new ListObjectsV2Request().withBucketName(bucketName);
    ListObjectsV2Result result = s3Client.listObjectsV2(listObjectRequest);
    List<S3ObjectSummary> objectSummaries = result.getObjectSummaries();
        return objectSummaries.stream().map(S3ObjectSummary::getKey).collect(Collectors.toList());
}

    private String preSignedUrl(String fileName) {
        Date expdate = new Date();
        long time = expdate.getTime();
        int hour = 24;
        time = time + hour * 60 * 60 * 1000;
        GeneratePresignedUrlRequest generatePresignedUrlRequest = new GeneratePresignedUrlRequest(fileName, bucketName).withMethod(HttpMethod.GET)
                .withExpiration(expdate);
        URL url = s3Client.generatePresignedUrl(generatePresignedUrlRequest);
        return url.toString();
    }

    public String uploadFile(MultipartFile file) {
        File fileObj = convertMultiPartFileToFile(file);
        String fileName = "video" + "_" + file.getOriginalFilename();
        s3Client.putObject(new PutObjectRequest(bucketName, fileName, fileObj));
        fileObj.delete();
        return "File uploaded : " + fileName;
    }

    public String deleteFile(String fileName) {
        s3Client.deleteObject(bucketName, fileName);
        return fileName + " removed ...";
    }


    private File convertMultiPartFileToFile(MultipartFile file) {
        File convertedFile = new File(Objects.requireNonNull(file.getOriginalFilename()));
        try (FileOutputStream fos = new FileOutputStream(convertedFile)) {
            fos.write(file.getBytes());
        } catch (IOException e) {
            log.error("Error converting multipartFile to file", e);
        }
        return convertedFile;
    }

    public byte[] downloadFile(String fileName) {
        S3Object s3Object = s3Client.getObject(bucketName, fileName);
        S3ObjectInputStream inputStream = s3Object.getObjectContent();
        try {
            byte[] content = IOUtils.toByteArray(inputStream);
            return content;
        } catch (IOException e) {
            e.printStackTrace();
        }
        return null;
    }

   public  byte[] getFileById(String id) throws IOException {
        try {
            // Fetch the file from S3
            S3Object s3Object = s3Client.getObject(bucketName, id);
            S3ObjectInputStream inputStream = s3Object.getObjectContent();
            // Convert the input stream to a byte array
            return IOUtils.toByteArray(inputStream); // Apache Commons IO

        } catch (AmazonS3Exception e) {
            throw new FileNotFoundException("File with ID " + id + " not found in S3.");
        } catch (IOException e) {
            throw new IOException("Error retrieving file from S3: " + e.getMessage());
        }
    }


    public URL generateStreamingUrl(String fileName) {
        Date expiration = new Date(System.currentTimeMillis() + 60 * 60 * 1000L); // 1 hour
        GeneratePresignedUrlRequest request = new GeneratePresignedUrlRequest(bucketName, fileName)
                .withMethod(HttpMethod.GET)
                .withExpiration(expiration);

        return s3Client.generatePresignedUrl(request);

    }




}
