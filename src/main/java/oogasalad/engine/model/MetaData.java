package oogasalad.engine.model;

/**
 * The {@code MetaData} record stores metadata information for an entity, including a title, an
 * author, and a description.
 *
 * @author Will He, Owen Jennings
 */
public record MetaData(String gameTitle, String author, String gameDescription) {
}
