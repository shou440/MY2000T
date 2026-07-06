
utils = require("utils") 

DevScript = {
	device_no= 0,
	polling_index = 0,
    
}




DevScript.DevTable=
{
	
	{dev=2,caption=0.215,percent=0.0666},
	{dev=5,caption=0.215,percent=0.0666},
	{dev=6,caption=0.215,percent=0.0666},
	{dev=7,caption=0.215,percent=0.0666},
	{dev=8,caption=0.215,percent=0.0666},
	{dev=9,caption=0.215,percent=0.0666},
	{dev=10,caption=0.215,percent=0.0666},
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

	
	
	for j=1,#self.DevTable do
		--gathercontainer:onParam(self.DevTable[j].dev,paramNO,paramValue)
		print("salve dev"..self.DevTable[j].dev..",paramValue"..paramValue.."\n")
	end
	
	
end

