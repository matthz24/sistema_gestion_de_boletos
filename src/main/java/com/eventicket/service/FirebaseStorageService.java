/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.eventicket.service;

import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.Storage;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 *
 * @author josem
 */
@Service
@RequiredArgsConstructor
public class FirebaseStorageService {

    @Value("${firebase.bucket.name}")
    private String bucketName;
    @Value("${firebase.storage.path}")
    private String storagePath;

    private final Storage storage;

    // Sube una imagen al bucket y devuelve la URL firmada
    public String uploadImage(MultipartFile archivo, String carpeta,
            String prefijo, Long id) throws IOException {

        String nombreOriginal = archivo.getOriginalFilename();
        String extension = "";
        if (nombreOriginal != null && nombreOriginal.contains(".")) {
            extension = nombreOriginal.substring(nombreOriginal.lastIndexOf("."));
        }
        String nombreArchivo = prefijo + getFormattedNumber(id) + extension;

        File archivoTemporal = convertToFile(archivo);
        try {
            return uploadToFirebase(
                    archivoTemporal,
                    carpeta,
                    nombreArchivo,
                    archivo.getContentType()
            );
        } catch (IOException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new IOException("No fue posible almacenar la imagen en Firebase.", e);
        } finally {
            if (archivoTemporal.exists()) {
                archivoTemporal.delete();
            }
        }
    }

    private File convertToFile(MultipartFile multipartFile) throws IOException {
        File tempFile = File.createTempFile("upload-", ".tmp");
        try (FileOutputStream fos = new FileOutputStream(tempFile)) {
            fos.write(multipartFile.getBytes());
        }
        return tempFile;
    }

    private String uploadToFirebase(
            File file,
            String carpeta,
            String nombreArchivo,
            String contentType)
            throws IOException {
        BlobId blobId = BlobId.of(bucketName,
                storagePath + "/" + carpeta + "/" + nombreArchivo);
        BlobInfo blobInfo = BlobInfo.newBuilder(blobId)
                .setContentType(contentType != null ? contentType : "application/octet-stream")
                .build();

        storage.create(blobInfo, Files.readAllBytes(file.toPath()));

        // URL firmada con caducidad 
        return storage.signUrl(blobInfo, 1825, TimeUnit.DAYS).toString();
    }

    //14 dígitos con ceros a la izquierda 
    private String getFormattedNumber(long id) {
        return String.format("%014d", id);
    }
}
