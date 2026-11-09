package org.example.eventpro.exception;

public class IdempotencyConflictException extends RuntimeException {
    public IdempotencyConflictException(String message) { super(message); }
    public IdempotencyConflictException(String key, Long reservationId) {
        super("La clé d'idempotence « " + key + " » a déjà été utilisée avec une autre réservation ou un autre montant (réservation demandée : " + reservationId + ")");
    }
}
