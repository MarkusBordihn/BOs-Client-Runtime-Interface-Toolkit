/*
 * Copyright 2026 Markus Bordihn
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and
 * associated documentation files (the "Software"), to deal in the Software without restriction,
 * including without limitation the rights to use, copy, modify, merge, publish, distribute,
 * sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or
 * substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT
 * NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND
 * NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM,
 * DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package de.markusbordihn.clientruntimeinterfacetoolkit.testrunner.data;

import java.util.List;
import java.util.Objects;

public record SceneReset(
    int radius,
    boolean entities,
    List<String> entityTypes,
    List<String> keepTags,
    boolean items,
    boolean inventory,
    boolean effects,
    boolean fire,
    boolean health,
    boolean food,
    boolean experience) {

  public static final String PARAM_RADIUS = "radius";
  public static final String PARAM_ENTITIES = "entities";
  public static final String PARAM_ENTITY_TYPES = "entityTypes";
  public static final String PARAM_KEEP_TAGS = "keepTags";
  public static final String PARAM_ITEMS = "items";
  public static final String PARAM_INVENTORY = "inventory";
  public static final String PARAM_EFFECTS = "effects";
  public static final String PARAM_FIRE = "fire";
  public static final String PARAM_HEALTH = "health";
  public static final String PARAM_FOOD = "food";
  public static final String PARAM_EXPERIENCE = "experience";
  public static final int DEFAULT_RADIUS = 64;
  public static final SceneReset DEFAULT =
      new SceneReset(
          DEFAULT_RADIUS, true, List.of(), List.of(), true, true, true, true, true, true, false);

  public SceneReset {
    entityTypes = List.copyOf(Objects.requireNonNull(entityTypes, "entityTypes"));
    keepTags = List.copyOf(Objects.requireNonNull(keepTags, "keepTags"));
  }

  public SceneReset withRadius(int radius) {
    return new SceneReset(
        radius,
        this.entities,
        this.entityTypes,
        this.keepTags,
        this.items,
        this.inventory,
        this.effects,
        this.fire,
        this.health,
        this.food,
        this.experience);
  }

  public SceneReset withEntities(boolean entities) {
    return new SceneReset(
        this.radius,
        entities,
        this.entityTypes,
        this.keepTags,
        this.items,
        this.inventory,
        this.effects,
        this.fire,
        this.health,
        this.food,
        this.experience);
  }

  public SceneReset withEntityTypes(String... entityTypes) {
    return new SceneReset(
        this.radius,
        this.entities,
        List.of(entityTypes),
        this.keepTags,
        this.items,
        this.inventory,
        this.effects,
        this.fire,
        this.health,
        this.food,
        this.experience);
  }

  public SceneReset withKeepTags(String... keepTags) {
    return new SceneReset(
        this.radius,
        this.entities,
        this.entityTypes,
        List.of(keepTags),
        this.items,
        this.inventory,
        this.effects,
        this.fire,
        this.health,
        this.food,
        this.experience);
  }

  public SceneReset withItems(boolean items) {
    return new SceneReset(
        this.radius,
        this.entities,
        this.entityTypes,
        this.keepTags,
        items,
        this.inventory,
        this.effects,
        this.fire,
        this.health,
        this.food,
        this.experience);
  }

  public SceneReset withInventory(boolean inventory) {
    return new SceneReset(
        this.radius,
        this.entities,
        this.entityTypes,
        this.keepTags,
        this.items,
        inventory,
        this.effects,
        this.fire,
        this.health,
        this.food,
        this.experience);
  }

  public SceneReset withEffects(boolean effects) {
    return new SceneReset(
        this.radius,
        this.entities,
        this.entityTypes,
        this.keepTags,
        this.items,
        this.inventory,
        effects,
        this.fire,
        this.health,
        this.food,
        this.experience);
  }

  public SceneReset withFire(boolean fire) {
    return new SceneReset(
        this.radius,
        this.entities,
        this.entityTypes,
        this.keepTags,
        this.items,
        this.inventory,
        this.effects,
        fire,
        this.health,
        this.food,
        this.experience);
  }

  public SceneReset withHealth(boolean health) {
    return new SceneReset(
        this.radius,
        this.entities,
        this.entityTypes,
        this.keepTags,
        this.items,
        this.inventory,
        this.effects,
        this.fire,
        health,
        this.food,
        this.experience);
  }

  public SceneReset withFood(boolean food) {
    return new SceneReset(
        this.radius,
        this.entities,
        this.entityTypes,
        this.keepTags,
        this.items,
        this.inventory,
        this.effects,
        this.fire,
        this.health,
        food,
        this.experience);
  }

  public SceneReset withExperience(boolean experience) {
    return new SceneReset(
        this.radius,
        this.entities,
        this.entityTypes,
        this.keepTags,
        this.items,
        this.inventory,
        this.effects,
        this.fire,
        this.health,
        this.food,
        experience);
  }

  public Parameters toWorldReset() {
    return Parameters.of()
        .with(PARAM_RADIUS, this.radius)
        .with(PARAM_ENTITIES, this.entities)
        .withStrings(PARAM_ENTITY_TYPES, this.entityTypes)
        .withStrings(PARAM_KEEP_TAGS, this.keepTags)
        .with(PARAM_ITEMS, this.items)
        .with(PARAM_INVENTORY, this.inventory)
        .with(PARAM_EFFECTS, this.effects)
        .with(PARAM_FIRE, this.fire)
        .with(PARAM_HEALTH, this.health)
        .with(PARAM_FOOD, this.food)
        .with(PARAM_EXPERIENCE, this.experience);
  }
}
