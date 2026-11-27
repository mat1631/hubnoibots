package com.example.hubnoibots;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "usuarios",
        indices = {@Index(value = "email", unique = true)}
)
public class Usuario {

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String email = "";

    @NonNull
    public String senha = "";

    @NonNull
    public String salt = "";
}