package com.tuapp.restauranteapp

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val dbHelper = DatabaseHelper(this)
        setContent { MainScreen(dbHelper) }
    }
}

@Composable
fun MainScreen(dbHelper: DatabaseHelper) {
    var menuText by remember { mutableStateOf("Cargando menú...") }
    var secondOptions by remember { mutableStateOf(listOf<String>()) }
    var pricePerMenu by remember { mutableStateOf(0.0) }
    val context = LocalContext.current

    val quantities = remember { mutableStateMapOf<String, Int>() }
    var cliente by remember { mutableStateOf("") }

    // Cargar menú
    LaunchedEffect(Unit) {
        val db = dbHelper.readableDatabase
        val cursor = db.rawQuery("SELECT entrada, segundo, precio FROM menus LIMIT 1", null)
        if (cursor.moveToFirst()) {
            val entrada = cursor.getString(0)
            val segundos = cursor.getString(1)
            pricePerMenu = cursor.getDouble(2)
            menuText = "Menú del día:\nEntrada: $entrada\nPrecio: S/ $pricePerMenu"
            secondOptions = segundos.split("/").filter { it.isNotBlank() }
            secondOptions.forEach { quantities[it] = 0 }
        } else {
            menuText = "Menú del día aún no creado"
        }
        cursor.close()
        db.close()
    }

    val total by derivedStateOf { quantities.values.sum() * pricePerMenu }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("🍽 Restaurante App", style = MaterialTheme.typography.headlineMedium)
        Text(menuText)

        Button(onClick = { context.startActivity(Intent(context, CreateMenuActivity::class.java)) }) {
            Text("Crear Menú")
        }

        Spacer(modifier = Modifier.height(10.dp))

        // NOMBRE DEL CLIENTE
        OutlinedTextField(
            value = cliente,
            onValueChange = { cliente = it },
            label = { Text("Nombre del Cliente") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        // SEGUNDOS CON CHECK Y CANTIDAD
        if (secondOptions.isNotEmpty()) {
            Text("Selecciona los segundos y la cantidad:")
            secondOptions.forEach { second ->
                var selected by remember { mutableStateOf(false) }
                var qty by remember { mutableStateOf(0) }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Checkbox(
                        checked = selected,
                        onCheckedChange = {
                            selected = it
                            if (!it) qty = 0
                            quantities[second] = qty
                        }
                    )
                    Text(second, modifier = Modifier.weight(1f))
                    Row {
                        Button(onClick = {
                            if (selected) {
                                qty++
                                quantities[second] = qty
                            }
                        }) { Text("+") }
                        Text(qty.toString(), modifier = Modifier.padding(horizontal = 8.dp))
                        Button(onClick = {
                            if (selected && qty > 0) {
                                qty--
                                quantities[second] = qty
                            }
                        }) { Text("-") }
                    }
                    Text("S/ ${qty * pricePerMenu}")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text("Total: S/ $total", style = MaterialTheme.typography.titleMedium)
        } else {
            Text("No hay segundos disponibles")
        }

        // BOTÓN REGISTRAR VENTA
        Button(onClick = {
            if (cliente.isBlank()) {
                menuText = "⚠️ Ingrese el nombre del cliente"
                return@Button
            }
            val detalle = quantities.filter { it.value > 0 }
                .map { "${it.key}:${it.value}" }
                .joinToString(";")

            if (detalle.isEmpty()) {
                menuText = "⚠️ Seleccione al menos un segundo"
                return@Button
            }

            val db = dbHelper.writableDatabase
            val cursor = db.rawQuery("SELECT id FROM menus LIMIT 1", null)
            if (cursor.moveToFirst()) {
                val menuId = cursor.getInt(0)
                db.execSQL(
                    "INSERT INTO ventas (menu_id, cliente, fecha, detalle, total) VALUES (?, ?, date('now'), ?, ?)",
                    arrayOf(menuId, cliente, detalle, total)
                )
                menuText = "✅ Venta registrada para $cliente\n$detalle\nTotal: S/ $total"
                // Reiniciar campos
                secondOptions.forEach { quantities[it] = 0 }
                cliente = ""
            } else {
                menuText = "⚠️ No hay menú del día"
            }
            cursor.close()
            db.close()
        }) {
            Text("Registrar Venta")
        }

        Button(onClick = { context.startActivity(Intent(context, ReportActivity::class.java)) }) {
            Text("Ver Reportes")
        }
    }
}
