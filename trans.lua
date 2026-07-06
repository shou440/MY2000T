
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


function DevScript:init()

	print("on init:",device)
	
	if device ~= nil then 
		self.device_no = device.device_no
	else
		self.device_no = 0
	end
    
	print("onInit()",self.device_no)
end


--读取有功数据
function DevScript:onsetparam(paramNO,paramValue)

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

