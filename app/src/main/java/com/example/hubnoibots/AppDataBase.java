package com.example.hubnoibots;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(
        entities = {Usuario.class, Tarefa.class},
        version = 3,
        exportSchema = false
)
public abstract class AppDataBase extends RoomDatabase {

    private static volatile AppDataBase instancia;

    public static final ExecutorService EXECUTOR =
            Executors.newSingleThreadExecutor();

    public abstract UsuarioDao usuarioDao();

    public abstract TarefaDao tarefaDao();

    private static final Migration MIGRATION_1_2 =
            new Migration(1, 2) {
                @Override
                public void migrate(
                        @NonNull SupportSQLiteDatabase database
                ) {
                    database.execSQL(
                            "CREATE TABLE IF NOT EXISTS tarefas (" +
                                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                    "usuarioId INTEGER NOT NULL, " +
                                    "titulo TEXT NOT NULL, " +
                                    "descricao TEXT NOT NULL, " +
                                    "dataHora INTEGER NOT NULL)"
                    );

                    database.execSQL(
                            "CREATE INDEX IF NOT EXISTS " +
                                    "index_tarefas_usuarioId " +
                                    "ON tarefas (usuarioId)"
                    );
                }
            };

    private static final Migration MIGRATION_2_3 =
            new Migration(2, 3) {
                @Override
                public void migrate(
                        @NonNull SupportSQLiteDatabase database
                ) {
                    database.execSQL(
                            "ALTER TABLE tarefas " +
                                    "ADD COLUMN concluida INTEGER NOT NULL DEFAULT 0"
                    );
                }
            };

    public static AppDataBase getInstance(Context context) {
        if (instancia == null) {
            synchronized (AppDataBase.class) {
                if (instancia == null) {
                    instancia = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDataBase.class,
                                    "hubnoibots_local.db"
                            )
                            .addMigrations(
                                    MIGRATION_1_2,
                                    MIGRATION_2_3
                            )
                            .build();
                }
            }
        }

        return instancia;
    }
}