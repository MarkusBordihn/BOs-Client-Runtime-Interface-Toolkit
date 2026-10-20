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

import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopEntityAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopFillRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGameModeRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGameRulesAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGameRulesRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGiveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopGrant;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopHello;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopInventoryClearRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopMessage;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopMessageType;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopPlayerStateRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRefusal;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRemoveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequestEnvelope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRequestType;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopResponse;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopResponseEnvelope;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopResponseType;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopRevocation;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopSpawnRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopStructureAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopStructureRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopStructureSaveRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTeleportRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTimeAcknowledgement;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.CoopTimeRequest;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.ServerPlayerSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.StructureMirror;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.coop.StructureRotation;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.BlockPositionSnapshot;
import de.markusbordihn.clientruntimeinterfacetoolkit.data.state.GameMode;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.ToIntFunction;

public final class CoopPayloadCodec {

  private CoopPayloadCodec() {}

  public static byte[] encode(CoopMessage message) {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (DataOutputStream out = new DataOutputStream(bytes)) {
      out.writeByte(message.type().id());
      writeMessage(out, message);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }

    byte[] payload = bytes.toByteArray();
    if (payload.length > CoopProtocol.MAX_PAYLOAD_BYTES) {
      throw new IllegalStateException("Cooperation payload is too large: " + payload.length);
    }

    return payload;
  }

  public static CoopMessage decode(byte[] payload) throws CoopProtocolException {
    if (payload.length > CoopProtocol.MAX_PAYLOAD_BYTES) {
      throw new CoopProtocolException("Cooperation payload is too large: " + payload.length);
    }

    try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(payload))) {
      CoopMessage message = readMessage(in);
      if (in.read() != -1) {
        throw new CoopProtocolException("Trailing bytes after a cooperation message.");
      }

      return message;
    } catch (EOFException e) {
      throw new CoopProtocolException("Truncated cooperation message.");
    } catch (IOException e) {
      throw new CoopProtocolException("Unreadable cooperation message: " + e.getMessage());
    }
  }

  private static void writeMessage(DataOutputStream out, CoopMessage message) throws IOException {
    switch (message.type()) {
      case HELLO -> out.writeInt(((CoopHello) message).protocol());
      case GRANT -> writeGrant(out, (CoopGrant) message);
      case REVOCATION -> writeRevocation(out, (CoopRevocation) message);
      case REQUEST -> writeRequestEnvelope(out, (CoopRequestEnvelope) message);
      case RESPONSE -> writeResponseEnvelope(out, (CoopResponseEnvelope) message);
    }
  }

  private static void writeGrant(DataOutputStream out, CoopGrant grant) throws IOException {
    out.writeInt(grant.protocol());
    writeStringList(out, grant.capabilities());
    writeString(out, grant.grantId());
  }

  private static void writeRevocation(DataOutputStream out, CoopRevocation revocation)
      throws IOException {
    writeString(out, revocation.grantId());
    writeString(out, revocation.reason());
  }

  private static void writeRequestEnvelope(DataOutputStream out, CoopRequestEnvelope envelope)
      throws IOException {
    writeString(out, envelope.grantId());
    out.writeInt(envelope.requestId());
    writeRequest(out, envelope.request());
  }

  private static void writeResponseEnvelope(DataOutputStream out, CoopResponseEnvelope envelope)
      throws IOException {
    out.writeInt(envelope.requestId());
    writeResponse(out, envelope.response());
  }

  private static void writeRequest(DataOutputStream out, CoopRequest request) throws IOException {
    out.writeByte(request.type().id());
    switch (request.type()) {
      case TELEPORT -> writeTeleport(out, (CoopTeleportRequest) request);
      case GIVE -> writeGive(out, (CoopGiveRequest) request);
      case TIME -> out.writeLong(((CoopTimeRequest) request).dayTime());
      case PLAYER_STATE, INVENTORY_CLEAR -> {}
      case FILL -> writeFill(out, (CoopFillRequest) request);
      case SPAWN -> writeSpawn(out, (CoopSpawnRequest) request);
      case REMOVE -> writeUuid(out, ((CoopRemoveRequest) request).entity());
      case STRUCTURE -> writeStructure(out, (CoopStructureRequest) request);
      case STRUCTURE_SAVE -> writeStructureSave(out, (CoopStructureSaveRequest) request);
      case GAME_RULES -> writeGameRules(out, ((CoopGameRulesRequest) request).gameRules());
      // Enum#ordinal is on the wire: add GameMode values at the end.
      case GAME_MODE -> out.writeByte(((CoopGameModeRequest) request).gameMode().ordinal());
    }
  }

  private static void writeTeleport(DataOutputStream out, CoopTeleportRequest teleport)
      throws IOException {
    out.writeDouble(teleport.x());
    out.writeDouble(teleport.y());
    out.writeDouble(teleport.z());
  }

  private static void writeGive(DataOutputStream out, CoopGiveRequest give) throws IOException {
    writeString(out, give.itemId());
    out.writeInt(give.count());
    out.writeInt(give.slot());
  }

  private static void writeFill(DataOutputStream out, CoopFillRequest fill) throws IOException {
    writeBlockPosition(out, fill.from());
    writeBlockPosition(out, fill.to());
    writeString(out, fill.block());
  }

  private static void writeSpawn(DataOutputStream out, CoopSpawnRequest spawn) throws IOException {
    writeString(out, spawn.entityType());
    out.writeDouble(spawn.x());
    out.writeDouble(spawn.y());
    out.writeDouble(spawn.z());
    out.writeFloat(spawn.yaw());
    out.writeFloat(spawn.pitch());
    writeString(out, spawn.nbt(), CoopProtocol.MAX_NBT_BYTES);
    out.writeBoolean(spawn.noAi());
  }

  private static void writeStructure(DataOutputStream out, CoopStructureRequest structure)
      throws IOException {
    writeString(out, structure.structure());
    writeBlockPosition(out, structure.position());
    // Enum#ordinal is on the wire: add StructureRotation and StructureMirror values at the end.
    out.writeByte(structure.rotation().ordinal());
    out.writeByte(structure.mirror().ordinal());
  }

  private static void writeStructureSave(DataOutputStream out, CoopStructureSaveRequest structure)
      throws IOException {
    writeString(out, structure.structure());
    writeBlockPosition(out, structure.from());
    writeBlockPosition(out, structure.to());
  }

  private static void writeUuid(DataOutputStream out, UUID uuid) throws IOException {
    out.writeLong(uuid.getMostSignificantBits());
    out.writeLong(uuid.getLeastSignificantBits());
  }

  private static void writeBlockPosition(DataOutputStream out, BlockPositionSnapshot position)
      throws IOException {
    out.writeInt(position.x());
    out.writeInt(position.y());
    out.writeInt(position.z());
  }

  private static void writeResponse(DataOutputStream out, CoopResponse response)
      throws IOException {
    out.writeByte(response.type().id());
    switch (response.type()) {
      case REFUSAL -> writeRefusal(out, (CoopRefusal) response);
      case ACKNOWLEDGEMENT -> out.writeLong(((CoopAcknowledgement) response).gameTick());
      case PLAYER_SNAPSHOT -> writeSnapshot(out, (ServerPlayerSnapshot) response);
      case ENTITY_ACKNOWLEDGEMENT ->
          writeEntityAcknowledgement(out, (CoopEntityAcknowledgement) response);
      case STRUCTURE_ACKNOWLEDGEMENT ->
          writeStructureAcknowledgement(out, (CoopStructureAcknowledgement) response);
      case GAME_RULES_ACKNOWLEDGEMENT ->
          writeGameRulesAcknowledgement(out, (CoopGameRulesAcknowledgement) response);
      case TIME_ACKNOWLEDGEMENT ->
          writeTimeAcknowledgement(out, (CoopTimeAcknowledgement) response);
    }
  }

  private static void writeGameRulesAcknowledgement(
      DataOutputStream out, CoopGameRulesAcknowledgement acknowledgement) throws IOException {
    out.writeLong(acknowledgement.gameTick());
    writeGameRules(out, acknowledgement.previousGameRules());
  }

  private static void writeTimeAcknowledgement(
      DataOutputStream out, CoopTimeAcknowledgement acknowledgement) throws IOException {
    out.writeLong(acknowledgement.gameTick());
    out.writeLong(acknowledgement.previousDayTime());
  }

  private static void writeRefusal(DataOutputStream out, CoopRefusal refusal) throws IOException {
    writeString(out, refusal.errorCode());
    writeString(out, refusal.message());
  }

  private static void writeEntityAcknowledgement(
      DataOutputStream out, CoopEntityAcknowledgement acknowledgement) throws IOException {
    out.writeLong(acknowledgement.gameTick());
    writeUuid(out, acknowledgement.entity());
  }

  private static void writeStructureAcknowledgement(
      DataOutputStream out, CoopStructureAcknowledgement acknowledgement) throws IOException {
    out.writeLong(acknowledgement.gameTick());
    writeBlockPosition(out, acknowledgement.from());
    writeBlockPosition(out, acknowledgement.to());
  }

  private static void writeSnapshot(DataOutputStream out, ServerPlayerSnapshot snapshot)
      throws IOException {
    writeString(out, snapshot.dimension());
    out.writeDouble(snapshot.x());
    out.writeDouble(snapshot.y());
    out.writeDouble(snapshot.z());
    out.writeFloat(snapshot.yaw());
    out.writeFloat(snapshot.pitch());
    out.writeBoolean(snapshot.onGround());
    out.writeFloat(snapshot.health());
    out.writeInt(snapshot.foodLevel());
    out.writeInt(snapshot.experienceLevel());
    writeString(out, snapshot.gameMode());
    out.writeLong(snapshot.gameTick());
  }

  private static CoopMessage readMessage(DataInputStream in)
      throws IOException, CoopProtocolException {
    return switch (readType(in, CoopMessageType.values(), CoopMessageType::id, "message")) {
      case HELLO -> new CoopHello(in.readInt());
      case GRANT -> new CoopGrant(in.readInt(), readStringList(in), readString(in));
      case REVOCATION -> new CoopRevocation(readString(in), readString(in));
      case REQUEST -> new CoopRequestEnvelope(readString(in), in.readInt(), readRequest(in));
      case RESPONSE -> new CoopResponseEnvelope(in.readInt(), readResponse(in));
    };
  }

  private static CoopRequest readRequest(DataInputStream in)
      throws IOException, CoopProtocolException {
    return switch (readType(in, CoopRequestType.values(), CoopRequestType::id, "request")) {
      case TELEPORT -> new CoopTeleportRequest(in.readDouble(), in.readDouble(), in.readDouble());
      case GIVE -> new CoopGiveRequest(readString(in), in.readInt(), in.readInt());
      case TIME -> new CoopTimeRequest(in.readLong());
      case PLAYER_STATE -> CoopPlayerStateRequest.INSTANCE;
      case INVENTORY_CLEAR -> CoopInventoryClearRequest.INSTANCE;
      case FILL ->
          new CoopFillRequest(readBlockPosition(in), readBlockPosition(in), readString(in));
      case SPAWN ->
          new CoopSpawnRequest(
              readString(in),
              in.readDouble(),
              in.readDouble(),
              in.readDouble(),
              in.readFloat(),
              in.readFloat(),
              readString(in, CoopProtocol.MAX_NBT_BYTES),
              in.readBoolean());
      case REMOVE -> new CoopRemoveRequest(readUuid(in));
      case STRUCTURE ->
          new CoopStructureRequest(
              readString(in),
              readBlockPosition(in),
              readType(in, StructureRotation.values(), StructureRotation::ordinal, "rotation"),
              readType(in, StructureMirror.values(), StructureMirror::ordinal, "mirror"));
      case STRUCTURE_SAVE ->
          new CoopStructureSaveRequest(
              readString(in), readBlockPosition(in), readBlockPosition(in));
      case GAME_RULES -> new CoopGameRulesRequest(readGameRules(in));
      case GAME_MODE ->
          new CoopGameModeRequest(
              readType(in, GameMode.values(), GameMode::ordinal, "game mode"));
    };
  }

  private static UUID readUuid(DataInputStream in) throws IOException {
    return new UUID(in.readLong(), in.readLong());
  }

  private static BlockPositionSnapshot readBlockPosition(DataInputStream in) throws IOException {
    return new BlockPositionSnapshot(in.readInt(), in.readInt(), in.readInt());
  }

  private static CoopResponse readResponse(DataInputStream in)
      throws IOException, CoopProtocolException {
    return switch (readType(in, CoopResponseType.values(), CoopResponseType::id, "response")) {
      case REFUSAL -> new CoopRefusal(readString(in), readString(in));
      case ACKNOWLEDGEMENT -> new CoopAcknowledgement(in.readLong());
      case PLAYER_SNAPSHOT ->
          new ServerPlayerSnapshot(
              readString(in),
              in.readDouble(),
              in.readDouble(),
              in.readDouble(),
              in.readFloat(),
              in.readFloat(),
              in.readBoolean(),
              in.readFloat(),
              in.readInt(),
              in.readInt(),
              readString(in),
              in.readLong());
      case ENTITY_ACKNOWLEDGEMENT -> new CoopEntityAcknowledgement(in.readLong(), readUuid(in));
      case STRUCTURE_ACKNOWLEDGEMENT ->
          new CoopStructureAcknowledgement(
              in.readLong(), readBlockPosition(in), readBlockPosition(in));
      case GAME_RULES_ACKNOWLEDGEMENT ->
          new CoopGameRulesAcknowledgement(in.readLong(), readGameRules(in));
      case TIME_ACKNOWLEDGEMENT -> new CoopTimeAcknowledgement(in.readLong(), in.readLong());
    };
  }

  private static <E extends Enum<E>> E readType(
      DataInputStream in, E[] types, ToIntFunction<E> idOf, String kind)
      throws IOException, CoopProtocolException {
    int id = in.readUnsignedByte();
    for (E type : types) {
      if (idOf.applyAsInt(type) == id) {
        return type;
      }
    }

    throw new CoopProtocolException("Unknown cooperation " + kind + " type.");
  }

  private static void writeString(DataOutputStream out, String value) throws IOException {
    writeString(out, value, CoopProtocol.MAX_STRING_BYTES);
  }

  private static void writeString(DataOutputStream out, String value, int maximumBytes)
      throws IOException {
    byte[] encoded = value.getBytes(StandardCharsets.UTF_8);
    if (encoded.length > maximumBytes) {
      throw new IllegalStateException("Cooperation text is too long: " + encoded.length);
    }

    out.writeShort(encoded.length);
    out.write(encoded);
  }

  private static String readString(DataInputStream in) throws IOException, CoopProtocolException {
    return readString(in, CoopProtocol.MAX_STRING_BYTES);
  }

  private static String readString(DataInputStream in, int maximumBytes)
      throws IOException, CoopProtocolException {
    int length = in.readUnsignedShort();
    if (length > maximumBytes) {
      throw new CoopProtocolException("Cooperation text is too long: " + length);
    }

    byte[] encoded = new byte[length];
    in.readFully(encoded);
    return new String(encoded, StandardCharsets.UTF_8);
  }

  private static void writeStringList(DataOutputStream out, List<String> values)
      throws IOException {
    if (values.size() > CoopProtocol.MAX_CAPABILITIES) {
      throw new IllegalStateException("Cooperation list is too long: " + values.size());
    }

    out.writeByte(values.size());
    for (String value : values) {
      writeString(out, value);
    }
  }

  private static List<String> readStringList(DataInputStream in)
      throws IOException, CoopProtocolException {
    int size = in.readUnsignedByte();
    if (size > CoopProtocol.MAX_CAPABILITIES) {
      throw new CoopProtocolException("Cooperation list is too long: " + size);
    }

    List<String> values = new ArrayList<>(size);
    for (int i = 0; i < size; i++) {
      values.add(readString(in));
    }

    return List.copyOf(values);
  }

  private static void writeGameRules(DataOutputStream out, Map<String, String> gameRules)
      throws IOException {
    if (gameRules.size() > CoopGameRulesRequest.MAX_GAME_RULES) {
      throw new IllegalStateException("Cooperation game rules are too many: " + gameRules.size());
    }

    out.writeByte(gameRules.size());
    for (Map.Entry<String, String> gameRule : gameRules.entrySet()) {
      writeString(out, gameRule.getKey(), CoopGameRulesRequest.MAX_NAME_BYTES);
      writeString(out, gameRule.getValue(), CoopGameRulesRequest.MAX_VALUE_BYTES);
    }
  }

  private static Map<String, String> readGameRules(DataInputStream in)
      throws IOException, CoopProtocolException {
    int size = in.readUnsignedByte();
    if (size > CoopGameRulesRequest.MAX_GAME_RULES) {
      throw new CoopProtocolException("Cooperation game rules are too many: " + size);
    }

    Map<String, String> gameRules = new LinkedHashMap<>();
    for (int i = 0; i < size; i++) {
      String name = readString(in, CoopGameRulesRequest.MAX_NAME_BYTES);
      if (gameRules.put(name, readString(in, CoopGameRulesRequest.MAX_VALUE_BYTES)) != null) {
        throw new CoopProtocolException("Cooperation game rule " + name + " is repeated.");
      }
    }

    return gameRules;
  }
}
