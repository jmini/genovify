export type Tag = 'new' | 'old';

export interface Account {
    id: string;
    tags?: Tag[];
}
