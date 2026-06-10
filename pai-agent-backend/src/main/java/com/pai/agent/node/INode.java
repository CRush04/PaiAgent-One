package com.pai.agent.node;

import java.util.Map;

/**
 * L2 节点执行层 - 统一节点接口
 * 每种节点只需实现 execute() 方法，关心输入 → 输出
 */
public interface INode {

    /** 节点类型标识 */
    String getTypeId();

    /**
     * 执行节点逻辑
     * @param input 输入参数（来自上游节点输出或用户输入）
     * @return 输出参数（传递给下游节点）
     */
    Map<String, Object> execute(Map<String, Object> input);
}
