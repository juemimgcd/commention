-- KEYS: reservation, pending, outbox; ARGV: orderId, userId, voucherId
local due = redis.call('ZSCORE', KEYS[2], ARGV[1])
local now = tonumber(redis.call('TIME')[1])
if not due or tonumber(due) > now then return 0 end
local r = redis.call('HMGET', KEYS[1], 'id','userId','voucherId','status','recoveryAttempts')
if r[1] ~= ARGV[1] or r[2] ~= ARGV[2] or r[3] ~= ARGV[3] or r[4] ~= 'RESERVED' then return -1 end
if redis.call('ZSCORE', KEYS[3], ARGV[1]) then
    redis.call('ZADD', KEYS[2], 'XX', now + 30, ARGV[1])
    return 2 -- 还在 Outbox，交给 Publisher，不消耗重放额度
end
local attempts = tonumber(r[5])
if not attempts or attempts < 0 or attempts ~= math.floor(attempts) then return -1 end
if attempts >= 3 then
    redis.call('ZADD', KEYS[2], 'XX', now + 300, ARGV[1])
    return -2 -- 不再自动重放，但仍定期查 DB，允许修复晚到的终态
end
-- 此时不知道原消息仍在 MQ、已死信还是已丢失。允许受控重复投递。
redis.call('HINCRBY', KEYS[1], 'recoveryAttempts', 1)
redis.call('ZADD', KEYS[3], 'NX', now, ARGV[1])
redis.call('ZADD', KEYS[2], 'XX', now + 180, ARGV[1])
return 1