package fixture.declarations;

import java.util.ArrayList;

public class Nesting extends ArrayList<Nesting.List> {

    private List own;

    private java.util.List<List.Node> other;

    public static class List {

        public static class Node {

            private List.Node next;

            public interface Visitor {

                interface Child {
                }

                void visit(List.Node node);
            }
        }
    }

    private class Inner {

        public Nesting outer() {
            return Nesting.this;
        }
    }
}

class Second {

    private Nesting.List.Node other;
}
