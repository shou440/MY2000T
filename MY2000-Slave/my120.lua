
utils = require("utils") 
local bit = require "bit32"
local math=require "math"

DevScript = {
	device_no= 0,
	polling_index = 0,
	param_no = 0,
	param_value = 1.0,
	need_param = false
    
}


function DevScript:init()

	print("on init:",device)
	
	if device ~= nil then 
		self.device_no = device.device_no
	else
		self.device_no = 0
	end
    
	print("onInit()",self.device_no)
end


--轮询函数
function DevScript:polling()
    
	
	local modbus_cmd = {}
	
	if self.polling_index == 0 then 
	
		local modbus_cmd = string.char( 0x04, 0x0B,0xBD,0x00,0x02)
	
		self:send(modbus_cmd,"onProccessP")
		
	elseif self.polling_index == 1 then
	
		local modbus_cmd = string.char(  0x04, 0x0B,0xF0,0x00,0x05)
		self:send(modbus_cmd,"onProccessQ")
	elseif self.polling_index == 2 then
	
		local modbus_cmd = string.char(  0x03, 0x0B,0xEB,0x00,0x03)
		self:send(modbus_cmd,"onProccessParam")
		
	end
	
	self.polling_index = self.polling_index+1
	if self.polling_index > 2 then
		self.polling_index = 0
	end
	
	
    
end



--读取无功数据
function DevScript:onProccessP(rec)
	
	
	if #rec ~= 0x02*2+5 then
		return false
	end
	
	
	--设置遥测数据
	local nValue = utils:getInt32(rec,4,true)
	yccontainer:setYCValue(self.device_no,1,nValue)
	print("read P",nValue)
	
end

--读取无功数据
function DevScript:onProccessQ(rec)
	
	
	if #rec ~= 0x05*2+5 then
		return false
		
	end
	
	
	--设置遥测数据
	local nValue = utils:getInt32(rec,4,true)   --无功
	yccontainer:setYCValue(self.device_no,2,nValue)
	
	print("read Q:",nValue)
	
	
	nValue = utils:getInt32(rec,8,true)   --视在功率
	yccontainer:setYCValue(self.device_no,3,nValue)
	
	print("read S:",nValue)
	
	
	nValue = utils:getWord(rec,12,true)   --功率因数
	yccontainer:setYCValue(self.device_no,4,nValue)
	
	print("read Cos:",nValue)
	
	
end

--读取无功数据
function DevScript:onProccessParam(rec)
	
	
	
	--设置遥测数据
	if #rec ~= 0x03*2+5 then
		return false
		
	end
	
	
	--设置遥测数据
	local nValue = utils:getWord(rec,4,true)   --有功百分比
	yccontainer:setYCValue(self.device_no,5,nValue)
	
	print("read P Percent:",nValue)
	
	nValue = utils:getWord(rec,6,true)   --有功响应时间
	yccontainer:setYCValue(self.device_no,6,nValue)
	
	print("read XY time:",nValue)
	
	nValue = utils:getWord(rec,8,true)   --无功百分比
	yccontainer:setYCValue(self.device_no,7,nValue)
	
	print("read Q Percent:",nValue)
	
	
	
end

--读取有功
function DevScript:onreceived(rec)
    
    print("onreceived",rec,self.device_id)
end


function DevScript:onyksel()
    
    print("onyksel")
end

function DevScript:onykcommit()
    
    print("onykcommit")
end


--发送数据
function DevScript:send(cmd,funcName)
  
  print("MY120 set3333 Param\n")
  
    gather:sendData(cmd,funcName)
end

--发送数据
function DevScript:setYXValue(yxValue)
  
	
    gather:sendData(cmd,funcName)
end

--读取有功数据
function DevScript:setP(fValue)

	-- 1. 用 table 存储字节
	local modbus_cmd = {0x06, 0x00, 0x00, 0x00, 0x00}

	print("MY120 set22222 Param:", fValue)

	local nValue = math.floor(fValue)

	print("MY120 set3333 bit:", bit)   -- 注意：bit 变量未定义？如果你用的是 bit32 库，可能需要 require

	local high = bit.band(bit.rshift(nValue, 8), 0xFF)
	local low  = bit.band(nValue, 0xFF)   -- ❗ 你原来漏了第二个参数，已修正

	-- 2. 直接修改 table 中的元素（索引从 1 开始）
	modbus_cmd[3] = high
	modbus_cmd[4] = low

	-- 3. 需要发送时再转成字符串
	local cmd_str = string.char(table.unpack(modbus_cmd))
	-- 假设你有发送函数 send_to_device(cmd_str)
	

	
	self:send(cmd_str,"111")
	
	
	
end

--读取有功数据
function DevScript:onParamHasSet(rec)

	
	
	
end

--读取有功数据
function DevScript:onsetparam(paramNO,paramValue)

	
	if paramNO == 1 then
		print("MY120 set1111 Param:",paramNO,paramValue)
		print("\n")
		self:setP(paramValue)
	elseif paramNO == 2 then
	
	end
	
	
	
end


