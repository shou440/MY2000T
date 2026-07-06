
utils = require("utils") 
local bit = require "bit32"
local math=require "math"

DevScript = {
	device_no= 0,
	polling_index = 0,
	param_no = 0,
	param_value = 1.0,
	need_param = true,
	paramset_mode = 0,
	paramset_counter = 0,
	agc_expect = 0,
	avc_expect = 0,
	cos_expect = 0,
    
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
	
	--启动时需要设置功率调节功能开启
	if self.need_param then
	
		self:setParamMode()
		
		return
		
	end
	
	--判断是否需要设置定值
	self.paramset_counter = self.paramset_counter+1
	if self.paramset_counter > 10 then
		
		
		if self.paramset_mode ==  1 then
			
			self:setP()
			return
			
		elseif self.paramset_mode == 2 then
		
		
		elseif self.paramset_mode == 3 then
		
			
		end
	
	end
	
	
	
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
	local nValue = utils:getInt32(rec,4,true,false)/1000
	yccontainer:setYCValue(self.device_no,1,nValue)
	print("read P",nValue)
	
end

--读取无功数据
function DevScript:onProccessQ(rec)
	
	
	if #rec ~= 0x05*2+5 then
		return false
		
	end
	
	
	--设置遥测数据
	local nValue = utils:getInt32(rec,4,true,false)/1000   --无功
	yccontainer:setYCValue(self.device_no,2,nValue)
	
	print("read Q:",nValue)
	
	
	nValue = utils:getInt32(rec,8,true,false)/1000   --视在功率
	yccontainer:setYCValue(self.device_no,3,nValue)
	
	print("read S:",nValue)
	
	
	nValue = utils:getWord(rec,12,true,false)   --功率因数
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
	nValue = nValue/100
	yccontainer:setYCValue(self.device_no,5,nValue)
	
	print("read P Percent:",nValue)
	
	nValue = utils:getWord(rec,6,true)   --有功响应时间
	yccontainer:setYCValue(self.device_no,6,nValue)
	
	print("read XY time:",nValue)
	
	nValue = utils:getWord(rec,8,true)   --无功百分比
	nValue = nValue/10
	yccontainer:setYCValue(self.device_no,7,nValue)
	
	print("read Q Percent:",nValue)
	
	
	
end

--设置功率模式
function DevScript:setParamMode()
    
    local modbus_cmd = string.char( 0x10, 0x0B,0xFE,0x00,0x02,0x04,0x00,0xAA,0x00,0xA1)
	
	self:send(modbus_cmd,"onParamMode")
end


--接收到功率模式设置响应
function DevScript:onParamMode(rec)
    
	print("param mode set success1\n")
	
    --设置遥测数据
	if #rec ~= 8 then
		return false
		
	end
	
	print("param mode set success\n")
	
	self.need_param = false
	return true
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
  
 
  
    gather:sendData(cmd,funcName)
end

--发送数据
function DevScript:setYXValue(yxValue)
  
	
    gather:sendData(cmd,funcName)
end

--设置有功数据
function DevScript:setP()

	-- 1. 用 table 存储字节
	local modbus_cmd = string.char(0x10, 0x0B,0xEB,0x00,0x01,0x02,0x00,0xAA)
	local nValue = math.floor(self.agc_expect)
	
	local high = bit.band(bit.rshift(nValue, 8), 0xFF)
	local low  = bit.band(nValue, 0xFF)   -- 
	
	modbus_cmd = string.char(0x10, 0x0B,0xEB,0x00,0x01,0x02,high,low)
	
	self:send(modbus_cmd,"onParamHasSet")
	
	
	
end

--读取有功数据
function DevScript:onParamHasSet(rec)

	
	print("paramset OK\n")
	self.paramset_counter = 0
	
end

--读取有功数据
function DevScript:onsetparam(paramNO,paramValue)


	
	if paramNO == 0 then
		print("MY120 set P:",paramNO,paramValue)
		print("\n")
		self.paramset_counter = 50
		self.paramset_mode = 1
		self.agc_expect = paramValue
		
		self:setP(paramValue)
	elseif paramNO == 1 then
		print("MY120 set Q:",paramNO,paramValue)
		print("\n")
		self.paramset_counter = 50
		self.paramset_mode = 2
		self.avc_expect = paramValue
		--self:setP(paramValue)
	elseif paramNO == 2 then
		print("MY120 set Cos:",paramNO,paramValue)
		print("\n")
		self.paramset_counter = 50
		self.paramset_mode = 3
		self.cos_expect = paramValue
		--self:setP(paramValue)
	end

end


