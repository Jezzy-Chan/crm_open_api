package com.example.crmopenapi.fxiaoke.object;

public enum FxiaokeObjectFamily {
    PRESET(
            FxiaokeObjectApiPaths.PRESET_CREATE,
            FxiaokeObjectApiPaths.PRESET_UPDATE,
            FxiaokeObjectApiPaths.PRESET_GET,
            FxiaokeObjectApiPaths.PRESET_QUERY,
            FxiaokeObjectApiPaths.PRESET_INVALID,
            FxiaokeObjectApiPaths.PRESET_DELETE,
            FxiaokeObjectApiPaths.PRESET_RECOVER,
            FxiaokeObjectApiPaths.PRESET_CHANGE_OWNER),
    CUSTOM(
            FxiaokeObjectApiPaths.CUSTOM_CREATE,
            FxiaokeObjectApiPaths.CUSTOM_UPDATE,
            FxiaokeObjectApiPaths.CUSTOM_GET,
            FxiaokeObjectApiPaths.CUSTOM_QUERY,
            FxiaokeObjectApiPaths.CUSTOM_INVALID,
            FxiaokeObjectApiPaths.CUSTOM_DELETE,
            FxiaokeObjectApiPaths.CUSTOM_RECOVER,
            null);

    private final String createPath;
    private final String updatePath;
    private final String getPath;
    private final String queryPath;
    private final String invalidPath;
    private final String deletePath;
    private final String recoverPath;
    private final String changeOwnerPath;

    FxiaokeObjectFamily(String createPath,
                        String updatePath,
                        String getPath,
                        String queryPath,
                        String invalidPath,
                        String deletePath,
                        String recoverPath,
                        String changeOwnerPath) {
        this.createPath = createPath;
        this.updatePath = updatePath;
        this.getPath = getPath;
        this.queryPath = queryPath;
        this.invalidPath = invalidPath;
        this.deletePath = deletePath;
        this.recoverPath = recoverPath;
        this.changeOwnerPath = changeOwnerPath;
    }

    public String createPath() {
        return createPath;
    }

    public String updatePath() {
        return updatePath;
    }

    public String getPath() {
        return getPath;
    }

    public String queryPath() {
        return queryPath;
    }

    public String invalidPath() {
        return invalidPath;
    }

    public String deletePath() {
        return deletePath;
    }

    public String recoverPath() {
        return recoverPath;
    }

    public String changeOwnerPath() {
        return changeOwnerPath;
    }
}
