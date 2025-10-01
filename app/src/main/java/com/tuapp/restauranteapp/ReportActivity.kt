package com.tuapp.restauranteapp

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.*

data class Venta(
    val cliente: String,
    val fecha: String,
    val entrada: String,
    val segundos: Map<String, Int>,
    val total: Double
)

class ReportActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val dbHelper = DatabaseHelper(this)
        setContent {
            ReportScreen(dbHelper)
        }
    }
}

@Composable
fun ReportScreen(dbHelper: DatabaseHelper) {
    val context = LocalContext.current
    var ventas by remember { mutableStateOf(listOf<Venta>()) }
    var totalDia by remember { mutableStateOf(0.0) }
    var total30Dias by remember { mutableStateOf(0.0) }

    // Cargar datos desde la base de datos
    LaunchedEffect(Unit) {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            """
            SELECT m.entrada, v.cliente, v.detalle, v.total, v.fecha
            FROM ventas v
            INNER JOIN menus m ON v.menu_id = m.id
            ORDER BY v.fecha DESC
            """.trimIndent(), null
        )

        val lista = mutableListOf<Venta>()
        var sumaDia = 0.0
        var suma30dias = 0.0

        val formatoFecha = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val hoy = formatoFecha.format(Date())

        val calendar30Dias = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -30) }
        val treintaDiasAtras = calendar30Dias.time

        while (cursor.moveToNext()) {
            val entrada = cursor.getString(0)
            val cliente = cursor.getString(1)
            val detalleStr = cursor.getString(2)
            val total = cursor.getDouble(3)
            val fecha = cursor.getString(4)

            // Convertir detalle en mapa (segundos y cantidades)
            val segundos: Map<String, Int?> = detalleStr.split(";")
                .mapNotNull {
                    val parts = it.split(":")
                    if (parts.size == 2) parts[0].trim() to parts[1].trim().toIntOrNull() else null
                }.toMap()

            lista.add(Venta(cliente, fecha, entrada, segundos as Map<String, Int>, total))

            val fechaDate = formatoFecha.parse(fecha) ?: continue

            // Total del día
            if (fecha.startsWith(hoy)) sumaDia += total

            // Total últimos 30 días
            if (!fechaDate.before(treintaDiasAtras)) suma30dias += total
        }

        cursor.close()
        db.close()

        ventas = lista
        totalDia = sumaDia
        total30Dias = suma30dias
    }

    // Layout con fondo y tarjetas
    Box(modifier = Modifier.fillMaxSize()) {
        // Fondo con imagen
        Image(
            painter = painterResource(id = R.drawable.fondo), // imagen en drawable
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("📊 Reporte de Ventas", style = MaterialTheme.typography.headlineMedium)
                    Text("Total del día: S/ $totalDia", style = MaterialTheme.typography.titleMedium)
                    Text("Total últimos 30 días: S/ $total30Dias", style = MaterialTheme.typography.titleMedium)
                }
            }

            // Botón volver al inicio
            Button(
                onClick = {
                    val intent = Intent(context, MainActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    context.startActivity(intent)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("🏠 Volver al Inicio")
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(ventas) { venta ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Cliente: ${venta.cliente}", style = MaterialTheme.typography.titleSmall)
                            Text("Fecha: ${venta.fecha}", style = MaterialTheme.typography.bodySmall)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Entrada: ${venta.entrada}", style = MaterialTheme.typography.bodyMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Segundos pedidos:", style = MaterialTheme.typography.bodyMedium)
                            venta.segundos.forEach { (segundo, cantidad) ->
                                Text("$segundo : $cantidad", style = MaterialTheme.typography.bodySmall)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Total: S/ ${venta.total}", style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        }
    }
}
