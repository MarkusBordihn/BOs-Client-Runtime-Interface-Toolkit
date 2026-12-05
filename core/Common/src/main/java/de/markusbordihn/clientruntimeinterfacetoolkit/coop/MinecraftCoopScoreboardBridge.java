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

package de.markusbordihn.clientruntimeinterfacetoolkit.coop;

import de.markusbordihn.clientruntimeinterfacetoolkit.data.api.ApiErrorCode;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopChangeAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopResponse;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopScoreAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopScoreboardDisplayRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopScoreboardObjectiveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopScoreboardScoreRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopScoreboardTeamRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ScoreboardRenderType;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ScoreboardScoreAction;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.TeamColor;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Team;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

final class MinecraftCoopScoreboardBridge {

  private MinecraftCoopScoreboardBridge() {}

  static CoopResponse objective(
      Scoreboard scoreboard, long gameTick, CoopScoreboardObjectiveRequest request) {
    Objective objective = scoreboard.getObjective(request.name());
    return switch (request.action()) {
      case ADD -> addObjective(scoreboard, objective, gameTick, request);
      case REMOVE -> {
        if (objective != null) {
          scoreboard.removeObjective(objective);
        }
        yield new CoopChangeAcknowledgement(gameTick, objective != null);
      }
      case MODIFY -> {
        if (objective == null) {
          yield unknownObjective(request.name());
        }
        yield new CoopChangeAcknowledgement(gameTick, applyObjectiveOptions(objective, request));
      }
    };
  }

  static CoopResponse display(
      Scoreboard scoreboard, long gameTick, CoopScoreboardDisplayRequest request) {
    Objective objective = null;
    if (request.objective() != null) {
      objective = scoreboard.getObjective(request.objective());
      if (objective == null) {
        return unknownObjective(request.objective());
      }
    }

    DisplaySlot slot = displaySlotOf(request);
    boolean changed = scoreboard.getDisplayObjective(slot) != objective;
    scoreboard.setDisplayObjective(slot, objective);
    return new CoopChangeAcknowledgement(gameTick, changed);
  }

  static CoopResponse score(
      Scoreboard scoreboard,
      ServerPlayer player,
      long gameTick,
      CoopScoreboardScoreRequest request) {
    Objective objective = null;
    if (request.objective() != null) {
      objective = scoreboard.getObjective(request.objective());
      if (objective == null) {
        return unknownObjective(request.objective());
      }
    }

    ScoreHolder target =
        request.target() == null ? player : ScoreHolder.forNameOnly(request.target());
    if (request.action() == ScoreboardScoreAction.RESET) {
      if (objective == null) {
        scoreboard.resetAllPlayerScores(target);
      } else {
        scoreboard.resetSinglePlayerScore(target, objective);
      }
      return new CoopScoreAcknowledgement(gameTick, 0);
    }

    if (objective.getCriteria().isReadOnly()) {
      return MinecraftCoopServerBridge.refusal(
          ApiErrorCode.INVALID_PARAMS,
          "The objective " + objective.getName() + " has a read-only criterion.");
    }

    ScoreAccess score = scoreboard.getOrCreatePlayerScore(target, objective);
    switch (request.action()) {
      case SET -> score.set(request.value());
      case ADD -> score.add(request.value());
      case REMOVE -> score.add(-request.value());
      default -> throw new IllegalStateException("Unhandled score action " + request.action());
    }

    return new CoopScoreAcknowledgement(gameTick, score.get());
  }

  static CoopResponse team(
      Scoreboard scoreboard,
      ServerPlayer player,
      long gameTick,
      CoopScoreboardTeamRequest request) {
    List<String> members =
        request.members().isEmpty() ? List.of(player.getScoreboardName()) : request.members();
    PlayerTeam team = request.name() == null ? null : scoreboard.getPlayerTeam(request.name());
    return switch (request.action()) {
      case ADD -> {
        boolean created = team == null;
        PlayerTeam addedTeam = created ? scoreboard.addPlayerTeam(request.name()) : team;
        boolean optionsChanged = applyTeamOptions(addedTeam, request);
        yield new CoopChangeAcknowledgement(gameTick, created || optionsChanged);
      }
      case REMOVE -> {
        if (team != null) {
          scoreboard.removePlayerTeam(team);
        }
        yield new CoopChangeAcknowledgement(gameTick, team != null);
      }
      case JOIN -> {
        if (team == null) {
          yield unknownTeam(request.name());
        }
        boolean changed = false;
        for (String member : members) {
          if (scoreboard.getPlayersTeam(member) != team) {
            changed |= scoreboard.addPlayerToTeam(member, team);
          }
        }
        yield new CoopChangeAcknowledgement(gameTick, changed);
      }
      case LEAVE -> {
        boolean changed = false;
        for (String member : members) {
          changed |= scoreboard.removePlayerFromTeam(member);
        }
        yield new CoopChangeAcknowledgement(gameTick, changed);
      }
      case MODIFY -> {
        if (team == null) {
          yield unknownTeam(request.name());
        }
        yield new CoopChangeAcknowledgement(gameTick, applyTeamOptions(team, request));
      }
    };
  }

  private static CoopResponse addObjective(
      Scoreboard scoreboard,
      Objective existing,
      long gameTick,
      CoopScoreboardObjectiveRequest request) {
    Optional<ObjectiveCriteria> criteria = ObjectiveCriteria.byName(request.criterion());
    if (criteria.isEmpty()) {
      return MinecraftCoopServerBridge.refusal(
          ApiErrorCode.INVALID_PARAMS, "Unknown criterion " + request.criterion() + ".");
    }

    if (existing != null) {
      if (existing.getCriteria() != criteria.get()) {
        return MinecraftCoopServerBridge.refusal(
            ApiErrorCode.INVALID_PARAMS,
            "The objective "
                + request.name()
                + " already exists with the criterion "
                + existing.getCriteria().getName()
                + ".");
      }

      return new CoopChangeAcknowledgement(gameTick, applyObjectiveOptions(existing, request));
    }

    scoreboard.addObjective(
        request.name(),
        criteria.get(),
        Component.literal(request.displayName() == null ? request.name() : request.displayName()),
        request.renderType() == null
            ? criteria.get().getDefaultRenderType()
            : renderTypeOf(request.renderType()),
        false,
        null);
    return new CoopChangeAcknowledgement(gameTick, true);
  }

  private static boolean applyObjectiveOptions(
      Objective objective, CoopScoreboardObjectiveRequest request) {
    boolean changed = false;
    if (request.displayName() != null) {
      changed |=
          update(
              objective.getDisplayName(),
              Component.literal(request.displayName()),
              objective::setDisplayName);
    }
    if (request.renderType() != null) {
      changed |=
          update(
              objective.getRenderType(),
              renderTypeOf(request.renderType()),
              objective::setRenderType);
    }

    return changed;
  }

  private static boolean applyTeamOptions(PlayerTeam team, CoopScoreboardTeamRequest request) {
    boolean changed = false;
    if (request.displayName() != null) {
      changed |=
          update(
              team.getDisplayName(),
              Component.literal(request.displayName()),
              team::setDisplayName);
    }
    if (request.color() != null) {
      changed |=
          update(
              team.getColor(), Optional.of(minecraftTeamColorOf(request.color())), team::setColor);
    }
    if (request.prefix() != null) {
      changed |=
          update(
              team.getPlayerPrefix(), Component.literal(request.prefix()), team::setPlayerPrefix);
    }
    if (request.suffix() != null) {
      changed |=
          update(
              team.getPlayerSuffix(), Component.literal(request.suffix()), team::setPlayerSuffix);
    }
    if (request.friendlyFire() != null) {
      changed |=
          update(team.isAllowFriendlyFire(), request.friendlyFire(), team::setAllowFriendlyFire);
    }
    if (request.nameTagVisibility() != null) {
      changed |=
          update(
              team.getNameTagVisibility(),
              Team.Visibility.valueOf(request.nameTagVisibility().name()),
              team::setNameTagVisibility);
    }

    return changed;
  }

  private static <T> boolean update(T current, T updated, Consumer<T> setter) {
    if (Objects.equals(current, updated)) {
      return false;
    }

    setter.accept(updated);
    return true;
  }

  private static DisplaySlot displaySlotOf(CoopScoreboardDisplayRequest request) {
    return switch (request.slot()) {
      case LIST -> DisplaySlot.LIST;
      case SIDEBAR ->
          request.teamColor() == null
              ? DisplaySlot.SIDEBAR
              : minecraftTeamColorOf(request.teamColor()).displaySlot();
      case BELOW_NAME -> DisplaySlot.BELOW_NAME;
    };
  }

  private static net.minecraft.world.scores.TeamColor minecraftTeamColorOf(TeamColor color) {
    return net.minecraft.world.scores.TeamColor.valueOf(color.name());
  }

  private static ObjectiveCriteria.RenderType renderTypeOf(ScoreboardRenderType renderType) {
    return switch (renderType) {
      case INTEGER -> ObjectiveCriteria.RenderType.INTEGER;
      case HEARTS -> ObjectiveCriteria.RenderType.HEARTS;
    };
  }

  private static CoopResponse unknownObjective(String name) {
    return MinecraftCoopServerBridge.refusal(
        ApiErrorCode.INVALID_PARAMS, "The objective " + name + " does not exist.");
  }

  private static CoopResponse unknownTeam(String name) {
    return MinecraftCoopServerBridge.refusal(
        ApiErrorCode.INVALID_PARAMS, "The team " + name + " does not exist.");
  }
}
