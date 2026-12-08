import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeWriter;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Map;
import javax.imageio.ImageIO;

// Ejecutar con ZXing Core en el classpath; no requiere dependencias nuevas.
class GenerarQrCatalogo {
    public static void main(String[] args) throws Exception {
        String enlace = "aleyleo://catalogo";
        var matriz = new QRCodeWriter().encode(enlace, BarcodeFormat.QR_CODE, 800, 800, Map.of(EncodeHintType.MARGIN, 4));
        var imagen = new BufferedImage(800, 800, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 800; y++) for (int x = 0; x < 800; x++) imagen.setRGB(x, y, matriz.get(x, y) ? 0x000000 : 0xFFFFFF);
        var destino = new File(args[0]);
        destino.getParentFile().mkdirs();
        ImageIO.write(imagen, "png", destino);
        var pixeles = imagen.getRGB(0, 0, 800, 800, null, 0, 800);
        var resultado = new MultiFormatReader().decode(new BinaryBitmap(new HybridBinarizer(new RGBLuminanceSource(800, 800, pixeles))));
        if (!enlace.equals(resultado.getText())) throw new IllegalStateException("El QR no se decodifica correctamente");
        System.out.println("QR generado y verificado: " + destino.getAbsolutePath());
    }
}
