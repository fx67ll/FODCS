package com.ruoyi.fx67ll.dortmund.domain;

/**
 * 回报组合多模型交叉复核能力。
 * <p>
 * 仅暴露是否可用、模型数量上限和已配置模型数量，供前端决定是否展示开关；
 * 不返回密钥、端点或具体模型清单，避免把部署期AI治理信息带入业务页面。
 *
 * @author fx67ll
 * @date 2026-12-01
 */
public class Fx67llDortmundCrossVerificationCapability {
    /** 是否具备至少两种可用模型 */
    private boolean available;

    /** 开启交叉复核时允许选择的最少模型数 */
    private int minModels;

    /** 当前部署允许选择的最多模型数 */
    private int maxModels;

    /** 当前配置的可用模型总数 */
    private int configuredModels;

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public int getMinModels() {
        return minModels;
    }

    public void setMinModels(int minModels) {
        this.minModels = minModels;
    }

    public int getMaxModels() {
        return maxModels;
    }

    public void setMaxModels(int maxModels) {
        this.maxModels = maxModels;
    }

    public int getConfiguredModels() {
        return configuredModels;
    }

    public void setConfiguredModels(int configuredModels) {
        this.configuredModels = configuredModels;
    }
}
