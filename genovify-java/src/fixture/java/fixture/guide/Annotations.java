package fixture.guide;

import java.util.Map;

import fixture.declarations.Info;
import fixture.model.Nullable;

@Deprecated(since = "2", forRemoval = true)
@SuppressWarnings({ "unused", "rawtypes" })
public class Annotations {

    @Info(name = "a", links = @Info.Link("b"))
    private String name;

    private Map.@Nullable Entry<String, @Nullable Integer> entry;
}
