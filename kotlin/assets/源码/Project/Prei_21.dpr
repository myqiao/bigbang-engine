program Prei_21;

uses
  Forms,
  Rei_21 in 'REI_21.PAS' {Rei40_21};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_21, Rei40_21);
  Application.Run;
end.
