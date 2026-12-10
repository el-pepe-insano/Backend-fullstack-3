package com.GodOfGames.Administrador.exceptions;

/** Error de una operacion de administracion, con el codigo HTTP que corresponde. */
public class AdminOperationException extends RuntimeException {

    private final int status;

    public AdminOperationException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }
}