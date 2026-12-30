import { Account } from './model/account';

export class AccountService {
    private readonly accounts: Map<string, Account> = new Map();

    load(id: string): Account {
        const account = this.accounts.get(id);
        if (account === undefined) {
            throw new Error('Not found: ' + id);
        }
        return account;
    }
}

export interface Listener {
    changed(account: Account): void;
}

export const LIMIT: number = 2;

export function describe(accounts: Account[]): string {
    let count = 0;
    outer: for (const account of accounts) {
        for (const tag of account.tags ?? []) {
            if (tag === 'old') {
                continue outer;
            }
        }
        count++;
    }
    if (count > LIMIT) {
        return 'it\'s "many"';
    } else {
        return accounts
                .filter((account) => {
                    return account.tags !== undefined;
                })
                .map((account) => account.id)
                .join();
    }
}
