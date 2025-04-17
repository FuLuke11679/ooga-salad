package oogasalad.authoring.view.util;

public enum AuthoringTheme {
    LIGHT("-fx-background-color: #ffffff;"),
    DARK("-fx-background-color: #2c2c2c; -fx-text-fill: white;"),
    DUKE("-fx-background-color:rgb(59, 69, 247); -fx-text-fill:rgb(167, 167, 167);"),
    UNC("-fx-background-color:rgb(59, 194, 247); -fx-text-fill:rgb(73, 73, 73);");

    private final String style;

    AuthoringTheme(String style) {
        this.style = style;
    }

    public String getStyle() {
        return style;
    }
}
