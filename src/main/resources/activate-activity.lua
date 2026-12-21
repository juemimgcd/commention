-- KEYS: stock, window, ready; ARGV: begin, end, initialStock
if redis.call('TYPE', KEYS[1]).ok ~= 'string'
or redis.call('TYPE', KEYS[2]).ok ~= 'hash'
or redis.call('TYPE', KEYS[3]).ok ~= 'string' then return -1 end
local stock = redis.call('GET', KEYS[1])
local w = redis.call('HMGET', KEYS[2], 'begin', 'end')
if not stock or (stock ~= '0' and not string.match(stock, '^[1-9]%d*$'))
or tonumber(stock) > 2147483647 or w[1] ~= ARGV[1] or w[2] ~= ARGV[2] then return -1 end
local state = redis.call('GET', KEYS[3])
if state == 'READY' then return 2 end
if state ~= 'PREPARED' or stock ~= ARGV[3] then return -1 end
redis.call('SET', KEYS[3], 'READY')
return 1