package com.guzloo.observability.controller;

import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.model.*;
import com.guzloo.observability.repo.FileService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.net.URL;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@CrossOrigin(origins = "http://127.0.0.1:5500")
@Slf4j
public class FileController {

    @Autowired
    private FileService service;
    @Autowired
    private AmazonS3 s3Client;


    public String bucketName = "uploadimageapp";


    @GetMapping("/")
    public String videoUploadStreamPage() {
           return "video";
    }

    @PostMapping("/upload")
    public ResponseEntity<String> uploadFile(@RequestParam(value = "file") MultipartFile file) {
        return new ResponseEntity<>(service.uploadFile(file), HttpStatus.OK);
    }

    @DeleteMapping("/delete/{fileName}")
    public ResponseEntity<String> deleteFile(@PathVariable String fileName) {
        return new ResponseEntity<>(service.deleteFile(fileName), HttpStatus.OK);
    }

    @GetMapping("/getallfile")
    public List<String> getAllFile() {
        return service.getAllfile();
    }

    @GetMapping("/download/{fileName}")
    public ResponseEntity<ByteArrayResource> downloadFile(@PathVariable String fileName) {
        byte[] data = service.downloadFile(fileName);
        ByteArrayResource resource = new ByteArrayResource(data);
        return ResponseEntity
                .ok()
                .contentLength(data.length)
                .header("Content-type", "application/octet-stream")
                .header("Content-disposition", "attachment; filename=\"" + fileName + "\"")
                .body(resource);
    }


    @GetMapping("/get/{id}")
    public ResponseEntity<byte[]> getFileById(@PathVariable String id) {

        try {
            byte[] fileById = service.getFileById(id);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentDisposition(ContentDisposition.attachment().filename(id).build());
            return ResponseEntity.ok()
                    .headers(headers)
                    .body(fileById);

        } catch (FileNotFoundException e) {

            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(("File with ID " + id + " not found").getBytes());
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(("Error retrieving file: " + e.getMessage()).getBytes());
        }
    }



/*    @PostMapping("/upload")
    public ResponseEntity<Map<String, String>> uploadVideo(@RequestParam("file") MultipartFile file) {
        try {
            String key = service.uploadVideo(file);
            return ResponseEntity.ok(Map.of("videoId", key));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error", e.getMessage()));
        }
    }*/




    @GetMapping("/stream/{videoName}")
    public ResponseEntity<Map<String, String>> streamurl(@PathVariable String videoName) {
        URL streamUrl = service.generateStreamingUrl(videoName);
        Map<String, String> map = new HashMap<>();
        map.put("streamUrl", streamUrl.toString());
        return ResponseEntity.ok(map);
    }

    @GetMapping("/video/{videoName}")
    public void streamVideo(
            @PathVariable String videoName,
            HttpServletRequest request,
            HttpServletResponse response) {

        try (S3Object s3Object = s3Client.getObject(bucketName, videoName)) {
            S3ObjectInputStream s3InputStream = s3Object.getObjectContent();
            ObjectMetadata metadata = s3Object.getObjectMetadata();

            long fileSize = metadata.getContentLength();
            String range = request.getHeader("Range");

            long start = 0;
            long end = fileSize - 1;

            if (range != null && range.startsWith("bytes=")) {
                String[] ranges = range.substring(6).split("-");
                start = Long.parseLong(ranges[0]);
                if (ranges.length > 1 && !ranges[1].isEmpty()) {
                    end = Long.parseLong(ranges[1]);
                }
            }

            long contentLength = end - start + 1;

            response.setStatus(HttpServletResponse.SC_PARTIAL_CONTENT);
            response.setContentType("video/mp4");
            response.setHeader("Accept-Ranges", "bytes");
            response.setHeader("Content-Range", String.format("bytes %d-%d/%d", start, end, fileSize));
            response.setHeader("Content-Length", String.valueOf(contentLength));

            // Skip to start
            s3InputStream.skip(start);

            byte[] buffer = new byte[1024];
            long bytesToRead = contentLength;
            OutputStream out = response.getOutputStream();

            while (bytesToRead > 0) {
                int bytesRead = s3InputStream.read(buffer, 0, (int) Math.min(buffer.length, bytesToRead));
                if (bytesRead == -1) break;
                out.write(buffer, 0, bytesRead);
                bytesToRead -= bytesRead;
            }

            s3InputStream.close();
            out.flush();

        } catch (IOException e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            e.printStackTrace();
        }
    }

}
