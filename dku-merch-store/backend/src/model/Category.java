package model;

import util.Json;

/** Category - a group of products, such as "Apparel". */
public class Category {

    private final String id;
    private final String name;
    private final String tagline;
    private final String image;   // photo used on the category tile

    public Category(String id, String name, String tagline, String image) {
        this.id = id;
        this.name = name;
        this.tagline = tagline;
        this.image = image;
    }

    public String getId() { return id; }
    public String getName() { return name; }

    public String toJson(int productCount) {
        return new Json()
                .put("id", id)
                .put("name", name)
                .put("tagline", tagline)
                .put("image", image)
                .put("count", productCount)
                .build();
    }
}
