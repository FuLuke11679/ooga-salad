package oogasalad.engine.config;

public class EntityMapping {
  private int id;
  private String entity;

  public EntityMapping() {} // Required for Jackson

  public EntityMapping(int id, String entity) {
    this.id = id;
    this.entity = entity;
  }

  public int getId() {
    return id;
  }

  public void setId(int id) {
    this.id = id;
  }

  public String getEntity() {
    return entity;
  }

  public void setEntity(String entity) {
    this.entity = entity;
  }
}
