package com.hmdp.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hmdp.dto.Result;
import com.hmdp.entity.Shop;
import com.hmdp.mapper.ShopMapper;
import com.hmdp.service.IShopService;
import com.hmdp.utils.RedisConstants;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.concurrent.TimeUnit;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Service
public class ShopServiceImpl extends ServiceImpl<ShopMapper, Shop> implements IShopService {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public Result queryById(Long id) {
        // 1. 从redis里查询商铺id
        String idKey = RedisConstants.CACHE_SHOP_KEY + id;
        String shopJson = stringRedisTemplate.opsForValue().get(idKey);
        // 2. 存在，直接返回
        if (StrUtil.isNotBlank(shopJson)) {
            Shop shop = JSONUtil.toBean(shopJson,
                    Shop.class);
            return Result.ok(shop);
        }
        // 店铺信息为空值
        if (shopJson != null) {
            return Result.fail("店铺不存在！");
        }
        // 3. 不存在，从数据库里查询商铺id
        Shop shop = getById(id);
        // 4. 不存在
        if (shop == null) {
            // 缓存空对象解决缓存穿透问题
            stringRedisTemplate.opsForValue().set(idKey,
                    "",
                    RedisConstants.CACHE_NULL_TTL,
                    TimeUnit.MINUTES);
            // 返回错误信息
            return Result.fail("店铺不存在！");
        }
        // 5. 存在，写入redis
        stringRedisTemplate.opsForValue().set(idKey,
                JSONUtil.toJsonStr(shop),
                RedisConstants.CACHE_SHOP_TTL,
                TimeUnit.MINUTES);
        // 6. 返回结果
        return Result.ok(shop);
    }

    @Override
    @Transactional
    public Result update(Shop shop) {
        // 1. 判断店铺是否存在
        Long id = shop.getId();
        if (id == null) {
            return Result.fail("店铺id不能为空！");
        }
        // 2. 店铺存在，更新数据库
        updateById(shop);
        // 3. 删除缓存
        String idKey = RedisConstants.CACHE_SHOP_KEY + id;
        stringRedisTemplate.delete(idKey);
        return Result.ok();
    }
}
