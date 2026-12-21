-- KEYS: stock, buyers, reservation, window, outbox, pending, ready, requests
-- ARGV: voucherId, userId, newOrderId, requestKey(可为空), maxPending
local function validType(key, expected)
    local t = redis.call('TYPE', key).ok
    return t == 'none' or t == expected
end
local expected = {'string','hash','hash','hash','zset','zset','string','hash'}
for i = 1, #expected do
    if not validType(KEYS[i], expected[i]) then
        return redis.error_reply('invalid seckill key type')
    end
end
local function result(code, id) return {code, id or ''} end
local requestKey = ARGV[4]
local maxPending = tonumber(ARGV[5])
if not maxPending or maxPending <= 0 or maxPending ~= math.floor(maxPending) then
    return redis.error_reply('invalid pending limit')
end

-- 先查已接受的请求，再查一人一券映射；售罄/结束后也能找回订单。
if requestKey ~= '' then
    local previous = redis.call('HGET', KEYS[8], requestKey)
    if previous then return result('2', previous) end
end
local owner = redis.call('HGET', KEYS[2], ARGV[2])
if owner then
    if requestKey ~= '' then
        -- 有界保存幂等键，防止同一用户反复构造新 token 占用内存。
        if redis.call('HLEN', KEYS[8]) >= 32 then return result('9') end
        redis.call('HSET', KEYS[8], requestKey, owner)
    end
    return result('2', owner)
end
if redis.call('GET', KEYS[7]) ~= 'READY' then return result('3') end
local window = redis.call('HMGET', KEYS[4], 'begin', 'end')
local beginTime, endTime = tonumber(window[1]), tonumber(window[2])
if not beginTime or not endTime or beginTime >= endTime then return result('3') end
local now = tonumber(redis.call('TIME')[1])
if now < beginTime then return result('4') end
if now >= endTime then return result('5') end
local stock = redis.call('GET', KEYS[1])
if not stock then return result('3') end
-- Redis DECR 只接受规范整数编码；预先检查避免脚本半途失败。
if stock ~= '0' and not string.match(stock, '^[1-9]%d*$') then
    return redis.error_reply('invalid stock')
end
local amount = tonumber(stock)
if not amount or amount > 2147483647 then return redis.error_reply('invalid stock') end
if amount == 0 then return result('1') end
if redis.call('EXISTS', KEYS[3]) == 1
    or redis.call('ZSCORE', KEYS[5], ARGV[3])
    or redis.call('ZSCORE', KEYS[6], ARGV[3]) then return result('6') end
if redis.call('ZCARD', KEYS[6]) >= maxPending then return result('8') end
if requestKey ~= '' and redis.call('HLEN', KEYS[8]) >= 32 then return result('9') end

redis.call('DECR', KEYS[1])
redis.call('HSET', KEYS[2], ARGV[2], ARGV[3])
redis.call('HSET', KEYS[3], 'id', ARGV[3], 'userId', ARGV[2], 'voucherId', ARGV[1],
    'status', 'RESERVED', 'createdAt', tostring(now), 'recoveryAttempts', '0')
redis.call('ZADD', KEYS[5], now, ARGV[3])
redis.call('ZADD', KEYS[6], now + 60, ARGV[3])
if requestKey ~= '' then redis.call('HSET', KEYS[8], requestKey, ARGV[3]) end
return result('0', ARGV[3])