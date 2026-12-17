package com.eventicket.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.common.BitMatrix;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import org.springframework.stereotype.Service;

@Service
public class QrCodeService {

    public byte[] generarPng(String token) throws WriterException, IOException {
        BitMatrix matriz = new QRCodeWriter().encode(
                token, BarcodeFormat.QR_CODE, 220, 220);

        try (ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            MatrixToImageWriter.writeToStream(matriz, "PNG", salida);
            return salida.toByteArray();
        }
    }
}
