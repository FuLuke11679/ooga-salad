package oogasalad.engine.config;

public class LevelSettings {
  private int width;
  private int height;
  private String edgePolicy;

  public int getWidth() {
    return width;
  }

  public void setWidth(int width) {
    this.width = width;
  }

  public int getHeight() {
    return height;
  }

  public void setHeight(int height) {
    this.height = height;
  }

  public String getEdgePolicy() {
    return edgePolicy;
  }

  public void setEdgePolicy(String edgePolicy) {
    this.edgePolicy = edgePolicy;
  }
}
