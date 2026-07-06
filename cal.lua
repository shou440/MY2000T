
utils = require("utils") 

DevScript = {
	device_no= 0,
	polling_index = 0,
	total_P = 0,
	total_Q = 0,
	cos = 0,
	total_caption = 5.15,
    
}


DevScript.DevTable=
{
	
	{dev=3,caption=0.35,percent=0.06796},
	{dev=5,caption=0.35,percent=0.06796},
	{dev=6,caption=0.65,percent=0.12621},
	{dev=7,caption=0.75,percent=0.1456},
	{dev=8,caption=0.75,percent=0.1456},
	{dev=9,caption=0.45,percent=0.0738},
	{dev=10,caption=1.3,percent=0.25247},
	{dev=11,caption=0.4,percent=0.07767},
	{dev=12,caption=0.15,percent=0.02912},
}


--读取有功数据
function DevScript:onparamset(paramNO,paramValue)

	print("trans",paramNO)
	print("\n")
	print("transValue",paramValue)
	print("\n")
	
	local fExpectValue = 0
	
	for j=1,#self.DevTable do
		local fValue = paramValue*self.DevTable[j].percent
		gathercontainer:onParam(self.DevTable[j].dev,paramNO,fValue)
		print("dev"..self.DevTable[j].dev..",paramValue"..fValue.."\n")
	end
	
end




--璁＄畻鏈夊姛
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
	
	devcontainer:settotal(self.total_P,self.total_Q,self.total_caption)
	yccontainer:setYCValue(4,1,self.total_P)
	yccontainer:setYCValue(4,2,self.total_Q)
	print("cal total:"..fTotalP.."\n")
	--print("cal total:"..self.total_P..","..self.total_Q..","..self.total_caption.."\n")
	
end

