package com.example.aleyleo_final.catalogo.model

import com.example.aleyleo_final.R
import java.text.NumberFormat
import java.util.Locale

data class Artesania(
    val codigo: String,
    val nombre: String,
    val categoria: String,
    val descripcion: String,
    val precio: Int,
    val imagen: Int,
    val stock: Int
)

object Catalogo {
    val productos = listOf(
        Artesania("ART-001", "Jarrón Tierra", "Cerámica", "Jarrón de arcilla en tonos terracota, modelado a mano. Una pieza cálida para flores secas. Alto: 22 cm.", 18990, R.drawable.art_jarron,stock=50),
        Artesania("ART-002", "Canasto Raíces", "Cestería", "Canasto de fibras naturales con asas trenzadas. Ideal para organizar pequeños objetos. Diámetro: 28 cm.", 15990, R.drawable.art_canasto,stock = 50 ),
        Artesania("ART-003", "Telar Atardecer", "Textiles", "Tapiz decorativo tejido con lana, formas geométricas y flecos. Medidas: 35 × 50 cm.", 24990, R.drawable.art_telar,stock=50),
        Artesania("ART-004", "Cuenco Bosque", "Madera", "Cuenco de madera tallada y terminación suave. Para decorar o guardar accesorios. Diámetro: 18 cm.", 12990, R.drawable.art_cuenco,stock=50),
        Artesania("ART-005", "Aros Luna", "Accesorios", "Aros de alambre de cobre trabajado a mano, con cuentas de color turquesa. Largo: 5 cm.", 8990, R.drawable.art_aros,stock=50),
        Artesania("ART-006", "Taza Amanecer", "Cerámica", "Taza de cerámica esmaltada con detalles pintados a mano. Capacidad: 300 ml.", 9990, R.drawable.art_taza,stock=50),
        Artesania("ART-007", "Macramé Nido", "Textiles", "Portamacetero anudado en cordón de algodón natural. Largo: 80 cm. Maceta de referencia no incluida.", 14990, R.drawable.art_macrame,stock=50),
        Artesania("ART-008", "Tabla Encuentro", "Madera", "Tabla de madera con mango y cordón para colgar. Terminación artesanal. Medidas: 30 × 18 cm.", 17990, R.drawable.art_tabla,stock=50),
        Artesania("ART-009", "Pulsera Semilla", "Accesorios", "Pulsera de cuentas de madera y detalles terracota, con cordón ajustable. Una pieza ligera para cada día.", 5990, R.drawable.art_pulsera,stock=50),
        Artesania("ART-010", "Bandeja Trama", "Cestería", "Bandeja redonda de fibra vegetal trenzada, con borde elevado. Diámetro: 32 cm.", 19990, R.drawable.art_bandeja,stock=50)
    )
    fun buscar(codigo: String): Artesania? = productos.find { it.codigo == codigo }
}

fun precioCLP(valor: Long): String = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CL"))
    .apply { maximumFractionDigits = 0 }.format(valor)
