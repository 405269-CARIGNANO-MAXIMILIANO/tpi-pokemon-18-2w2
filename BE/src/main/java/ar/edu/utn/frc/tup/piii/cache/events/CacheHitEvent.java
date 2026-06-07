package ar.edu.utn.frc.tup.piii.cache.events;

import org.springframework.context.ApplicationEvent;

public class CacheHitEvent extends ApplicationEvent {

    private final String cardId;

    public CacheHitEvent(Object source, String cardId) {
        super(source);
        this.cardId = cardId;
    }

    public String getCardId() {
        return cardId;
    }
}
