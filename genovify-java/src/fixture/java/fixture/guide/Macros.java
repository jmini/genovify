package fixture.guide;

import java.util.ArrayList;
import java.util.List;

import fixture.model.Account;
import fixture.model.AccountService;
import fixture.model.NotFoundException;

public class Macros {

    public Account load(AccountService accountService, String id) {
        Account account = accountService.read(id);
        if (account == null) {
            throw new NotFoundException(id);
        }
        return account;
    }

    public List<Account> loadAll(AccountService accountService, List<String> ids) {
        List<Account> result = new ArrayList<>();
        for (String item : ids) {
            Account account = accountService.read(item);
            if (account == null) {
                throw new NotFoundException(item);
            }
            result.add(account);
        }
        return result;
    }

    public static final String DEFAULT_ID = "1";
}
