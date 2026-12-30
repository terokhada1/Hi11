const express=require("express"),helmet=require("helmet"),cors=require("cors"),rateLimit=require("express-rate-limit"),bcrypt=require("bcryptjs"),jwt=require("jsonwebtoken"),crypto=require("node:crypto"),store=require("./store");
const app=express(),PORT=Number(process.env.PORT||3000);
const SECRET=process.env.JWT_SECRET||(process.env.NODE_ENV==="production"?"":"local-development-only-change-me");
if(!SECRET)throw new Error("JWT_SECRET must be set in production");
app.disable("x-powered-by");app.use(helmet());app.use(cors({origin:process.env.CORS_ORIGIN?process.env.CORS_ORIGIN.split(","):false}));
app.use(express.json({limit:"1mb"}));app.use("/api/auth",rateLimit({windowMs:900000,limit:30,standardHeaders:true,legacyHeaders:false}));
const tokenFor=u=>jwt.sign({sub:u.id,email:u.email},SECRET,{expiresIn:"12h",issuer:"hi11-api",audience:"hi11-android"});
function auth(req,res,next){const h=req.get("authorization")||"";try{if(!h.startsWith("Bearer "))throw Error();req.user=jwt.verify(h.slice(7),SECRET,{issuer:"hi11-api",audience:"hi11-android"});next()}catch{res.status(401).json({error:"Authentication required"})}}
const validEmail=e=>typeof e==="string"&&e.length<=254&&/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(e);
app.get("/health",(_req,res)=>res.json({ok:true,service:"hi11-api",time:new Date().toISOString()}));
app.post("/api/auth/register",async(req,res,next)=>{try{
 const email=String(req.body?.email||"").trim().toLowerCase(),password=req.body?.password;
 if(!validEmail(email)||typeof password!=="string"||password.length<10||password.length>128)return res.status(400).json({error:"Valid email and password (10-128 characters) required"});
 if(await store.findUser(email))return res.status(409).json({error:"Account already exists"});
 const user={id:crypto.randomUUID(),email,passwordHash:await bcrypt.hash(password,12),syncData:{},createdAt:new Date().toISOString()};
 await store.saveUser(user);res.status(201).json({accessToken:tokenFor(user),tokenType:"Bearer",expiresIn:43200});
 }catch(e){next(e)}});
app.post("/api/auth/login",async(req,res,next)=>{try{
 const email=String(req.body?.email||"").trim().toLowerCase(),password=req.body?.password,user=await store.findUser(email);
 if(!user||typeof password!=="string"||!(await bcrypt.compare(password,user.passwordHash)))return res.status(401).json({error:"Invalid email or password"});
 res.json({accessToken:tokenFor(user),tokenType:"Bearer",expiresIn:43200});
 }catch(e){next(e)}});
app.get("/api/sync",auth,async(req,res,next)=>{try{const u=await store.findById(req.user.sub);if(!u)return res.status(401).json({error:"Account no longer exists"});res.json({data:u.syncData||{},updatedAt:u.updatedAt||null})}catch(e){next(e)}});
app.put("/api/sync",auth,async(req,res,next)=>{try{
 const data=req.body?.data;if(!data||typeof data!=="object"||Array.isArray(data))return res.status(400).json({error:"JSON object data required"});
 if(Buffer.byteLength(JSON.stringify(data),"utf8")>512*1024)return res.status(413).json({error:"Sync data exceeds 512 KB"});
 const u=await store.findById(req.user.sub);if(!u)return res.status(401).json({error:"Account no longer exists"});
 u.syncData=data;u.updatedAt=new Date().toISOString();await store.saveUser(u);res.json({ok:true,updatedAt:u.updatedAt});
 }catch(e){next(e)}});
app.use((e,_req,res,_next)=>{console.error(e);res.status(500).json({error:"Internal server error"})});
if(require.main===module)app.listen(PORT,"0.0.0.0",()=>console.log("Hi11 API listening on "+PORT));
module.exports=app;
