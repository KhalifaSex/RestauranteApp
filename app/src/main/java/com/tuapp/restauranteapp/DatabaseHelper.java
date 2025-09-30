package com.tuapp.restauranteapp;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "restaurante.db";
    private static final int DB_VERSION = 2; // Incrementamos versión

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Tabla menus
        db.execSQL(
                "CREATE TABLE IF NOT EXISTS menus (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                        "fecha TEXT," +
                        "entrada TEXT," +
                        "segundo TEXT," +
                        "precio REAL" +
                        ")"
        );

        // Tabla ventas con cliente y detalle de segundos
        db.execSQL(
                "CREATE TABLE IF NOT EXISTS ventas (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                        "menu_id INTEGER," +
                        "cliente TEXT," +           // nombre del cliente
                        "fecha TEXT," +
                        "detalle TEXT," +           // ejemplo: "Arroz:2;Olluquito:1"
                        "total REAL," +             // precio total de la venta
                        "FOREIGN KEY(menu_id) REFERENCES menus(id)" +
                        ")"
        );
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // En desarrollo: eliminar tablas y recrear
        db.execSQL("DROP TABLE IF EXISTS ventas");
        db.execSQL("DROP TABLE IF EXISTS menus");
        onCreate(db);
    }
}
