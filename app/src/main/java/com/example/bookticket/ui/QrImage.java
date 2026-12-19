package com.example.bookticket.ui;

import android.graphics.Bitmap;
import android.graphics.Color;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.ReaderException;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import com.google.zxing.qrcode.QRCodeWriter;

/** Draws a QR code and reads one back from an image, as a gate scanner would. */
final class QrImage {
    private static final int SIZE = 480;

    private QrImage() {}

    static Bitmap create(String text) {
        try {
            BitMatrix matrix = new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, SIZE, SIZE);
            int[] pixels = new int[SIZE * SIZE];
            for (int i = 0; i < pixels.length; i++) {
                pixels[i] = matrix.get(i % SIZE, i / SIZE) ? Color.BLACK : Color.WHITE;
            }
            return Bitmap.createBitmap(pixels, SIZE, SIZE, Bitmap.Config.ARGB_8888);
        } catch (WriterException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    /** Returns the text in the QR code, or null when the image cannot be read. */
    static String read(Bitmap image) {
        int width = image.getWidth(), height = image.getHeight();
        int[] pixels = new int[width * height];
        image.getPixels(pixels, 0, width, 0, 0, width, height);
        try {
            return new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(
                    new RGBLuminanceSource(width, height, pixels)))).getText();
        } catch (ReaderException unreadable) {
            return null;
        }
    }
}
