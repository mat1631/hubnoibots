package com.example.hubnoibots;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface TarefaDao {

    @Insert
    long inserir(Tarefa tarefa);

    @Query("SELECT * FROM tarefas " +
            "WHERE usuarioId = :usuarioId " +
            "ORDER BY dataHora ASC")
    List<Tarefa> listarDoUsuario(long usuarioId);

    @Query("SELECT * FROM tarefas " +
            "WHERE usuarioId = :usuarioId " +
            "AND concluida = 0 " +
            "ORDER BY dataHora ASC")
    List<Tarefa> listarPendentes(long usuarioId);

    @Query("SELECT * FROM tarefas " +
            "WHERE usuarioId = :usuarioId " +
            "AND dataHora >= :inicio " +
            "AND dataHora < :fim " +
            "ORDER BY dataHora ASC")
    List<Tarefa> listarDoDia(long usuarioId, long inicio, long fim);

    @Query("SELECT * FROM tarefas WHERE id = :id LIMIT 1")
    Tarefa buscarPorId(long id);

    @Query("SELECT * FROM tarefas " +
            "WHERE concluida = 0 " +
            "AND dataHora > :agora " +
            "ORDER BY dataHora ASC")
    List<Tarefa> listarTodasFuturas(long agora);

    @Query("UPDATE tarefas SET concluida = 1 " +
            "WHERE id = :tarefaId AND usuarioId = :usuarioId")
    int concluir(long tarefaId, long usuarioId);

    @Query("DELETE FROM tarefas " +
            "WHERE id = :tarefaId AND usuarioId = :usuarioId")
    int excluir(long tarefaId, long usuarioId);
}