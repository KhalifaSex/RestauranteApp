package com.tuapp.restauranteapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class ReportActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val dbHelper = DatabaseHelper(this)
        setContent { ReportScreen(dbHelper) }
    }
}

@Composable
fun ReportScreen(dbHelper: DatabaseHelper) {
    var ventasList by remember { mutableStateOf(listOf<String>()) }

    LaunchedEffect(Unit) {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery(
            """
            SELECT m.entrada, v.segundo_seleccionado, m.precio, v.fecha
            FROM ventas v
            INNER JOIN menus m ON v.menu_id = m.id
            ORDER BY v.fecha DESC
            """.trimIndent(), null
        )
        val tempList = mutableListOf<String>()
        while (cursor.moveToNext()) {
            val entrada = cursor.getString(0)
            val segundo = cursor.getString(1)
            val precio = cursor.getDouble(2)
            val fecha = cursor.getString(3)
            tempList.add("Entrada: $entrada\nSegundo: $segundo\nPrecio: S/ $precio\nFecha: $fecha")
        }
        cursor.close()
        db.close()
        ventasList = tempList
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("📊 Lista de Ventas", style = MaterialTheme.typography.headlineMedium)

        if (ventasList.isEmpty()) {
            Text("No hay ventas registradas aún.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ventasList) { venta ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(venta, modifier = Modifier.padding(10.dp))
                    }
                }
            }
        }
    }
}
