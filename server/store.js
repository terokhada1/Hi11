const fs=require("node:fs/promises"),path=require("node:path");
const dir=process.env.DATA_DIR||path.join(__dirname,"data"),file=path.join(dir,"users.json");
let queue=Promise.resolve();
async function all(){try{const v=JSON.parse(await fs.readFile(file,"utf8"));return Array.isArray(v)?v:[]}catch(e){if(e.code==="ENOENT")return[];throw e}}
async function write(users){await fs.mkdir(dir,{recursive:true});const tmp=file+".tmp";await fs.writeFile(tmp,JSON.stringify(users,null,2),{mode:0o600});await fs.rename(tmp,file)}
function serial(fn){const p=queue.then(fn);queue=p.catch(()=>{});return p}
async function findUser(email){return(await all()).find(x=>x.email===email)||null}
async function findById(id){return(await all()).find(x=>x.id===id)||null}
async function saveUser(user){return serial(async()=>{const users=await all(),i=users.findIndex(x=>x.id===user.id||x.email===user.email);if(i<0)users.push(user);else users[i]=user;await write(users)})}
module.exports={findUser,findById,saveUser};
