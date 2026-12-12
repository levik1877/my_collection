package ru.MyCollection.App.exception;
import lombok.Getter;
import ru.MyCollection.App.dto.BanDto;


@Getter
public class BannedException extends RuntimeException {
    private final BanDto ban;
    public BannedException(BanDto ban) {
        super("User is banned");
        this.ban = ban;
    }
}
