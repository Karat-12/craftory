package in.crafttory.crafttory_backend.media.service;

public enum ImageResource {
    PRODUCTS("crafttory/products"),
    PACKAGES("crafttory/packages"),
    PERSONALIZATION("crafttory/personalizations");

    private final String folder;

    ImageResource(String folder) {
        this.folder = folder;
    }

    public String getFolder() {
        return folder;
    }
}
