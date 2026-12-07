package com.example.reciclaya.ui.scanner

data class BarcodeItem(
    val code: String,
    val name: String,
    val defaultWeightKg: Double,
    val material: String
)

object BarcodeCatalog {
    val catalog = listOf(
        BarcodeItem("7501055361326", "Refresco Coca-Cola 600ml PET", 0.035, "Plástico"),
        BarcodeItem("345656", "Botella de Agua Ciel 1L", 0.030, "Plástico"),
        BarcodeItem("7501000111111", "Lata de Aluminio Tecate 355ml", 0.015, "Metal"),
        BarcodeItem("7502000222222", "Frasco de Vidrio Nescafé 200g", 0.350, "Vidrio"),
        BarcodeItem("7503000333333", "Caja de Cartón Huevo", 0.250, "Papel"),
        BarcodeItem("7504000444444", "Teléfono Móvil Antiguo", 0.180, "Electrónico"),
        BarcodeItem("7505000555555", "Cáscara de Plátano / Orgánico", 0.100, "Orgánico")
    )

    fun findByCode(code: String): BarcodeItem? {
        val trimmed = code.trim()
        return catalog.find { it.code == trimmed }
    }
}
