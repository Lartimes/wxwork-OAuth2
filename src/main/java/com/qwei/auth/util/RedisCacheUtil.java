/*
 *
 *  * Copyright (c) 2025 - 2025 Lartimes
 *  * 保留所有权利。
 *  *
 *  * 本代码为个人开发成果，可用于非商业用途的学习和参考，
 *  * 未经本人许可，禁止用于商业项目或二次分发。
 *  * 联系方式:  Larimes2004@163.com
 *  * 个人主页:  https://github.com/Lartimes
 *
 */

package com.qwei.auth.util;

import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.*;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Component
public class RedisCacheUtil {


    private final RedisTemplate<String, Object> redisTemplate;

    public RedisCacheUtil(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }


    /**
     * HashSet
     *
     * @param key 键
     * @param map 对应多个键值
     *
     * @return true 成功 false 失败
     */
    public boolean hmset(String key, Map<Object, Object> map) {
        try {
            redisTemplate.opsForHash().putAll(key, map);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean hRemove(String key, Collection<Object> objects) {
        try {
            redisTemplate.opsForHash().delete(key, objects);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public RedisTemplate<String, Object> getRedisTemplate() {
        return redisTemplate;
    }

    // 接受一个管道
    public List pipeline(RedisCallback redisCallback) {
        return redisTemplate.executePipelined(redisCallback);
    }

    /**
     * 获取以指定前缀开头的所有键
     *
     * @param prefix 键的前缀
     *
     * @return 匹配的键列表
     */
    public List<String> getKeysByPrefix(String prefix) {
        List<String> keys = new ArrayList<>();
        ScanOptions scanOptions = ScanOptions.scanOptions().match(prefix + "*").build();
        try (Cursor<byte[]> cursorObj = Objects.requireNonNull(redisTemplate.getConnectionFactory())
                .getConnection().keyCommands().scan(scanOptions)) {
            while (cursorObj.hasNext()) {
                keys.add(Arrays.toString(cursorObj.next()));
            }
        }
        return keys;
    }

    /**
     * 另一种方法：直接使用 SDIFF 命令结合 SINTERSTORE
     *
     * @param keyA 集合 A 的键
     * @param keyB 集合 B 的键
     * @param dest 目标键，用于存储结果
     *
     * @return 结果集合
     */
    public Collection<Object> differenceIntersectionAlternative(String keyA, String keyB, String dest) {
        ZSetOperations<String, Object> zSetOperations = redisTemplate.opsForZSet();
//        ab 不存在的话， 初始化一个null
        if (!hasKey(keyA)) {
            return Collections.emptyList();
        }
        if (!hasKey(keyB)) {
            return getZSetByKey(keyA); //不存在交集
        }
        if (!hasKey(dest)) {
            zSetOperations.intersectAndStore(keyA, keyB, dest);
            expireBySeconds(dest, 60 * 20);//20min -- 30min
        }
        return zSetOperations.difference(keyA, dest);
    }

    /**
     * 是否存在普通的key
     *
     * @param key
     *
     * @return
     */
    public boolean hasKey(String key) {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(key));
//            return redisTemplate.opsForValue().get(key) != null;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 获取Collection 对象 按关注事件倒叙
     *
     * @param key
     *
     * @return
     */
    public Collection<Object> getZSetByKey(String key) {
        return redisTemplate.opsForZSet().reverseRange(key, 0, -1);
    }

    /**
     * 对key进行有效赋值，不赋值
     *
     * @param key
     * @param time
     *
     * @return
     */
    public boolean expireBySeconds(String key, long time) {
        return Boolean.TRUE.equals(redisTemplate.expire(key, time, TimeUnit.SECONDS));
    }

    public boolean isMember(String key, Long userId) {
        Double score = redisTemplate.opsForZSet().score(key, userId);
        return score != null;
    }

    public Set<ZSetOperations.TypedTuple<Object>> zSetGetByPage(String key, long pageNum, long pageSize) {
        try {
            if (Boolean.TRUE.equals(redisTemplate.hasKey(key))) {
                long start = (pageNum - 1) * pageSize;
                long end = pageNum * pageSize - 1;
                Long size = redisTemplate.opsForZSet().size(key);
                return redisTemplate.opsForZSet().reverseRangeWithScores(key, start, Math.min(size, end));
            }
            return null;
        } catch (Exception ignore) {
            return null;
        }
    }

    /**
     * 删除ZSET value
     *
     * @param key
     * @param value
     */
    public void removeZSetValue(String key, Long value) {
        redisTemplate.opsForZSet().remove(key, value);
    }

    /**
     * 添加ZSET
     */
    public Boolean addZSetWithScores(String key, Object targeId, Double score) {

        try {
            if (score == null) {
                score = (double) System.currentTimeMillis();
            }
            return redisTemplate.opsForZSet().add(key, targeId, score);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 普通缓存
     *
     * @param key
     * @param value
     *
     * @return SUCCESS
     */
    public boolean set(String key, Object value) {
        try {
            redisTemplate.opsForValue().set(key, value);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean set(String key, Object value, long seconds) {
        try {
            redisTemplate.opsForValue().set(key, value, seconds, TimeUnit.SECONDS);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }

    }

    public String getKey(String key) {
        Object o = redisTemplate.opsForValue().get(key);
        return o == null ? "" : o.toString();
    }

    public void deleteKey(String key) {
        redisTemplate.delete(key);
    }

    public Long countBits(String key) {
        return redisTemplate.execute(new RedisCallback<Long>() {
            @Override
            public Long doInRedis(RedisConnection connection) {
                // 执行 BITCOUNT 命令，统计整个 Bitmap 中 1 的个数
                return connection.stringCommands().bitCount(key.getBytes());
            }
        });
    }

    public void setBit(String key, long offset) {
        redisTemplate.opsForValue().setBit(key, offset, true);
    }

    public Long getBitAsLong(String key, long offset) {
        Boolean bitValue = redisTemplate.opsForValue().getBit(key, offset);
        return bitValue != null ? bitValue ? 1L : 0L : 0L;
    }

    /**
     * 根据key 获取list
     *
     * @param arr
     *
     * @return
     */
    public Collection<Object> sRandom(List<String> arr) {
        return redisTemplate.executePipelined((RedisCallback<?>) connection -> {
            for (String s : arr) {
                connection.zSetCommands().zRandMember(s.getBytes());
            }
            return null;
        });
    }

    /**
     * hashset get
     *
     * @param key
     *
     * @return
     */
    public Map<Object, Object> hmget(String key) {
        return redisTemplate.opsForHash().entries(key);
    }

    /**
     * 示例：添加成员到 ZSet，所有成员分数相同
     *
     * @param key     ZSet 的键
     * @param members 要添加的成员集合
     *
     * @return 添加成功的成员数量
     */
    public Boolean addMembers(String key, Set<Object> members) {
        ZSetOperations<String, Object> zSetOps = redisTemplate.opsForZSet();
        Set<ZSetOperations.TypedTuple<Object>> tuples = members.stream()
                .map(member -> new DefaultTypedTuple<Object>(member, (double) System.currentTimeMillis()))
                .collect(Collectors.toSet());
        Long add = zSetOps.add(key, tuples);
        if (add != null) {
            return Boolean.TRUE;
        }
        return Boolean.FALSE;
    }
}
