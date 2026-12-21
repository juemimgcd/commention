-- KEYS: reservation, buyers, outbox, pending
-- ARGV: orderId, userId, voucherId, outcome, existingOrderId(可为空)
local expected = {'hash','hash','zset','zset'}
for i = 1, #expected do
    local t = redis.call('TYPE', KEYS[i]).ok
    if t ~= 'none' and t ~= expected[i] then return -2 end
end
local r = redis.call('HMGET', KEYS[1], 'id', 'userId', 'voucherId', 'status', 'reason', 'existingOrderId')
if not r[1] then return 0 end
if r[1] ~= ARGV[1] or r[2] ~= ARGV[2] or r[3] ~= ARGV[3] then return -1 end
local outcome = ARGV[4]
local target, reason = nil, ''
if outcome == 'CREATED' then
    target = 'CREATED'
elseif outcome == 'DB_STOCK_UNAVAILABLE' then
    target, reason = 'REJECTED', outcome
elseif outcome == 'DB_ALREADY_PURCHASED' and ARGV[5] ~= '' then
    target, reason = 'REJECTED', outcome
else return -2 end
local function cleanup()
    redis.call('HDEL', KEYS[1], 'publishToken')
    redis.call('ZREM', KEYS[3], ARGV[1])
    redis.call('ZREM', KEYS[4], ARGV[1])
end
if r[4] == target and (target == 'CREATED' or r[5] == reason)
    and (r[6] or '') == ARGV[5] then
    cleanup()
    return 2
end
if r[4] ~= 'RESERVED' then return -2 end
local owner = redis.call('HGET', KEYS[2], ARGV[2])
if target == 'CREATED' then
    if not owner or owner == ARGV[1] then
        redis.call('HSET', KEYS[2], ARGV[2], ARGV[1])
    else return -2 end
elseif owner == ARGV[1] then
    if outcome == 'DB_ALREADY_PURCHASED' then
        redis.call('HSET', KEYS[2], ARGV[2], ARGV[5])
    else
        redis.call('HDEL', KEYS[2], ARGV[2])
    end
elseif outcome == 'DB_ALREADY_PURCHASED' and not owner then
    redis.call('HSET', KEYS[2], ARGV[2], ARGV[5])
end
redis.call('HSET', KEYS[1], 'status', target, 'reason', reason,
    'existingOrderId', ARGV[5], 'finishedAt', tostring(redis.call('TIME')[1]))
cleanup()
return 1