
utils = require("utils") 

DevScript = {
	device_no= 0,
	polling_index = 0,
	total_P = 0,
	total_Q = 0,
	cos = 0,
	total_caption = 0.65,
    
}


DevScript.DevTable=
{
	
	{dev=2,caption=0.05,percent=0.0666},
	{dev=5,caption=0.05,percent=0.0666},
	{dev=6,caption=0.05,percent=0.0666},
	{dev=7,caption=0.05,percent=0.0666},
	{dev=8,caption=0.05,percent=0.0666},
	{dev=9,caption=0.05,percent=0.0666},
	{dev=10,caption=0.05,percent=0.0666},
	{dev=11,caption=0.05,percent=0.0666},
	{dev=12,caption=0.05,percent=0.0666},
	{dev=13,caption=0.05,percent=0.0666},
	{dev=14,caption=0.05,percent=0.0666},
	{dev=15,caption=0.05,percent=0.0666},
	{dev=16,caption=0.05,percent=0.0666},
	{dev=17,caption=0.05,percent=0.0666},
	{dev=18,caption=0.05,percent=0.0666},

}


--读取有功数据
function DevScript:onparamset(paramNO,paramValue)

	print("trans",paramNO)
	print("\n")
	print("transValue",paramValue)
	print("\n")
	
	local percennt = paramValue/self.total_caption
	
	for j=1,#self.DevTable do
		local fValue = percennt*10000
		print("dev00"..self.DevTable[j].dev..",paramValue"..fValue.."\n")
		gathercontainer:onParam(self.DevTable[j].dev,paramNO,fValue)
		
	end
	
end


--计算有功
function DevScript:init()
	
	print("cal oninit \n")
	self.device_no= 0
	self.polling_index = 0
	self.total_P = 0
	self.total_Q = 0
	self.cos = 0
	self.total_caption = 0.65
	
	
end


--计算有功
function DevScript:caltick()

	
	local i = 0

	

	local fPValue = 0.0
	local fTotalP = 0
	for j=1,#self.DevTable do
		fPValue = yccontainer:getYCValue(self.DevTable[j].dev,1)
		fTotalP = fTotalP +fPValue 
	end
	self.total_P = fTotalP 


	
	local totalQ = 0
	for j=1,#self.DevTable do
		local fQValue = yccontainer:getYCValue(self.DevTable[j].dev,2)
		totalQ = totalQ +fQValue 
	end
	self.total_Q = totalQ 

	local fValue = 0
	for j=1,#self.DevTable do
		fValue  = fValue +self.DevTable[j].caption
	end
	self.total_caption = fValue 
	
	print("cal totalP:",self.total_P)
	print("cal totalQ:",self.total_Q)
	print("\n")	
	
	
	devcontainer:settotal(self.total_P,self.total_Q,self.total_caption)
	
end

