package gtnhqol.radialmenu.legacy;

/** A texture or asset name, the same on every version (the game renamed its own class twice). */
public final class ResourceLocation {

    private final String namespace;
    private final String path;

    public ResourceLocation(String path) {
        int colon = path.indexOf(':');
        this.namespace = colon < 0 ? "minecraft" : path.substring(0, colon);
        this.path = colon < 0 ? path : path.substring(colon + 1);
    }

    public ResourceLocation(String namespace, String path) {
        this.namespace = namespace;
        this.path = path;
    }

    public String getResourceDomain() {
        return namespace;
    }

    public String getResourcePath() {
        return path;
    }

    //#if <=1.20.1
    public net.minecraft.resources.ResourceLocation game() {
        return new net.minecraft.resources.ResourceLocation(namespace, path);
    }
    //#elif <=1.21.1
    public net.minecraft.resources.ResourceLocation game() {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(namespace, path);
    }
    //#else
    public net.minecraft.resources.Identifier game() {
        return net.minecraft.resources.Identifier.fromNamespaceAndPath(namespace, path);
    }
    //#endif

    @Override
    public boolean equals(Object other) {
        return other instanceof ResourceLocation
            && ((ResourceLocation) other).namespace.equals(namespace)
            && ((ResourceLocation) other).path.equals(path);
    }

    @Override
    public int hashCode() {
        return 31 * namespace.hashCode() + path.hashCode();
    }

    @Override
    public String toString() {
        return namespace + ":" + path;
    }
}
