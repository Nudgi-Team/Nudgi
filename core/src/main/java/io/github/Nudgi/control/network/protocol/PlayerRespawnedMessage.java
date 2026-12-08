package io.github.Nudgi.control.network.protocol;

public final class PlayerRespawnedMessage extends Message{
    private final int playerID;
    private final int tileID;

    public PlayerRespawnedMessage(int playerID, int tileID){
        super(SourceContext.SERVER);

        this.playerID = playerID;
        this.tileID = tileID;
    }

    private PlayerRespawnedMessage(SourceContext context, String[] args){
        super(context);

        playerID = Integer.parseInt(args[0]);
        tileID = Integer.parseInt(args[1]);
    }

    public int getPlayerID() {
        return playerID;
    }

    public int getTileID() {
        return tileID;
    }

    @Override
    protected String[] serialized() {
        return new String[] {
            String.valueOf(playerID),
            String.valueOf(tileID)
        };
    }
}
