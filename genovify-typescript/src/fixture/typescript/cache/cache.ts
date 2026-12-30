export interface Source<T> {
    load(key: string): Promise<T>;
}

export interface Sized {
    size: number;
}

export interface Clearable extends Sized {
    clear(): void;
}

export class CacheError extends Error {
}

export class Cache<T extends object> extends Map<string, T> {
    private requested: string[] = [];

    constructor(private readonly source: Source<T>) {
        super();
    }

    async find(key: string): Promise<T> {
        try {
            const value = this.get(key) ?? (await this.source.load(key));
            this.set(key, value);
            return value;
        } catch (error) {
            throw new CacheError(String(error));
        } finally {
            this.requested.push(key);
        }
    }
}

export async function first<T>(items: Promise<T[]>): Promise<T | undefined> {
    return (await items)[0];
}
