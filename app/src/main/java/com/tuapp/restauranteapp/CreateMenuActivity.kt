package com.tuapp.restauranteapp

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

class CreateMenuActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val dbHelper = DatabaseHelper(this)

        setContent {
            CreateMenuScreen(dbHelper)
        }
    }
}

@Composable
fun CreateMenuScreen(dbHelper: DatabaseHelper) {
    val context = LocalContext.current

    var entrada by remember { mutableStateOf("") }
    var segundo1 by remember { mutableStateOf("") }
    var segundo2 by remember { mutableStateOf("") }
    var segundo3 by remember { mutableStateOf("") }
    var precio by remember { mutableStateOf("") }
    var mensaje by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.fondo),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Crear Menú del Día", style = MaterialTheme.typography.headlineMedium)

            OutlinedTextField(value = entrada, onValueChange = { entrada = it }, label = { Text("Entrada") })
            OutlinedTextField(value = segundo1, onValueChange = { segundo1 = it }, label = { Text("Segundo 1") })
            OutlinedTextField(value = segundo2, onValueChange = { segundo2 = it }, label = { Text("Segundo 2") })
            OutlinedTextField(value = segundo3, onValueChange = { segundo3 = it }, label = { Text("Segundo 3") })
            OutlinedTextField(value = precio, onValueChange = { precio = it }, label = { Text("Precio") })

            Button(onClick = {
                val precioDouble = precio.toDoubleOrNull()
                if (entrada.isNotBlank() && (segundo1.isNotBlank() || segundo2.isNotBlank() || segundo3.isNotBlank()) && precioDouble != null) {
                    try {
                        val db = dbHelper.writableDatabase
                        // Eliminar menú anterior
                        db.execSQL("DELETE FROM menus")

                        // Unir segundos no vacíos
                        val segundos = listOf(segundo1, segundo2, segundo3).filter { it.isNotBlank() }.joinToString("/")
                        val stmt = db.compileStatement(
                            "INSERT INTO menus (fecha, entrada, segundo, precio) VALUES (date('now'), ?, ?, ?)"
                        )
                        stmt.bindString(1, entrada)
                        stmt.bindString(2, segundos)
                        stmt.bindDouble(3, precioDouble)
                        stmt.executeInsert()
                        db.close()

                        // Limpiar campos
                        entrada = ""
                        segundo1 = ""
                        segundo2 = ""
                        segundo3 = ""
                        precio = ""
                        mensaje = "✅ Menú guardado correctamente"

                        // Redirigir al MainActivity para que recargue el menú
                        val intent = Intent(context, MainActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        context.startActivity(intent)

                    } catch (e: Exception) {
                        mensaje = "⚠️ Error al guardar: ${e.message}"
                    }
                } else {
                    mensaje = "⚠️ Complete todos los campos correctamente"
                }
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Guardar Menú")
            }

            Button(onClick = {
                val intent = Intent(context, MainActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                context.startActivity(intent)
            }, modifier = Modifier.fillMaxWidth()) {
                Text("🏠 Volver al Inicio")
            }

            if (mensaje.isNotEmpty()) {
                Text(mensaje)
            }
        }
    }
}
