package pluginsfix.iceautomine.domain;

public record MineBounds(
        String worldName,
        int minX,
        int minY,
        int minZ,
        int maxX,
        int maxY,
        int maxZ
) {
    public MineBounds {
        worldName = worldName == null ? "" : worldName.trim();
        int lx = Math.min(minX, maxX);
        int rx = Math.max(minX, maxX);
        int ly = Math.min(minY, maxY);
        int ry = Math.max(minY, maxY);
        int lz = Math.min(minZ, maxZ);
        int rz = Math.max(minZ, maxZ);
        minX = lx;
        maxX = rx;
        minY = ly;
        maxY = ry;
        minZ = lz;
        maxZ = rz;
    }

    public boolean isValid() {
        return !worldName.isEmpty() && minY >= -64 && maxY <= 320;
    }

    public boolean contains(String world, int x, int y, int z) {
        if (world == null || !worldName.equalsIgnoreCase(world)) {
            return false;
        }
        return x >= minX && x <= maxX
                && y >= minY && y <= maxY
                && z >= minZ && z <= maxZ;
    }

    public long volume() {
        return (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
    }
}
