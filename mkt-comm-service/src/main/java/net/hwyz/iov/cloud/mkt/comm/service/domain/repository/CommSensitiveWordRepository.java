package net.hwyz.iov.cloud.mkt.comm.service.domain.repository;

import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommPage;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommSensitiveWord;
import net.hwyz.iov.cloud.mkt.comm.service.domain.model.CommSensitiveWordQuery;

import java.util.List;
import java.util.Optional;

/**
 * 敏感词仓储。
 *
 * @author hwyz_leo
 */
public interface CommSensitiveWordRepository {

    /**
     * 按词查询
     *
     * @param word 敏感词
     * @return 敏感词
     */
    Optional<CommSensitiveWord> findByWord(String word);

    /**
     * 新增
     *
     * @param word 敏感词
     * @return true=新建；false=已存在
     */
    boolean insertIgnore(CommSensitiveWord word);

    /**
     * 更新（分类/等级/状态）
     *
     * @param word 敏感词
     * @return 影响行数
     */
    int update(CommSensitiveWord word);

    /**
     * 删除
     *
     * @param word 敏感词
     * @return 影响行数
     */
    int delete(String word);

    /**
     * 检索（物理分页）
     *
     * @param query 检索条件
     * @return 分页结果
     */
    CommPage<CommSensitiveWord> search(CommSensitiveWordQuery query);

    /**
     * 读取全部生效敏感词（配置表，数量有界）
     *
     * @return 生效敏感词
     */
    List<CommSensitiveWord> findEnabled();
}
