package com.pai.agent.tool;

import java.util.Map;

/**
 * 工具接口 - 所有工具实现此接口
 */
public interface ITool {

    /** 工具名称（唯一标识） */
    String getName();

    /**
     * 执行工具
     * @param input 工具输入参数
     * @param config 工具配置
     * @return 工具输出
     */
    Map<String, Object> execute(Map<String, Object> input, Map<String, Object> config);
}
