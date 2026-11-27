package com.example.hubnoibots;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "tarefas",
        indices = {@Index("usuarioId")}
)
public class Tarefa {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long usuarioId;

    @NonNull
    public String titulo = "";

    @NonNull
    public String descricao = "";

    public long dataHora;

    @ColumnInfo(defaultValue = "0")
    public boolean concluida = false;
}