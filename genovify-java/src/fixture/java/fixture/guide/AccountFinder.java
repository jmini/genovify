package fixture.guide;

import java.util.List;

import fixture.model.Account;

public interface AccountFinder {

    /**
     * Finds the accounts of the team R&amp;D with a balance &lt; 0.
     *
     * @param limit a value &gt; 0
     */
    List<Account> find(int limit);
}
