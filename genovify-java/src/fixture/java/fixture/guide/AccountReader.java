package fixture.guide;

import fixture.model.Account;
import fixture.model.AccountService;
import fixture.model.NotFoundException;

public class AccountReader {

    public Account load(AccountService accountService, String id) {
        Account account = accountService.read(id);
        if (account == null) {
            throw new NotFoundException(id);
        }
        return account;
    }
}
